package com.rec.spark.service;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.rec.spark.config.SparkConfig;
import com.rec.spark.config.SparkProperties;
import com.rec.common.dto.ComputeRequestDTO;
import com.rec.common.dto.ComputeResultDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.spark.SparkConf;
import org.apache.spark.api.java.JavaPairRDD;
import org.apache.spark.api.java.JavaRDD;
import org.apache.spark.api.java.JavaSparkContext;
import org.apache.spark.mllib.recommendation.ALS;
import org.apache.spark.mllib.recommendation.MatrixFactorizationModel;
import org.apache.spark.mllib.recommendation.Rating;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;
import org.bson.Document;
import org.jblas.DoubleMatrix;
import org.springframework.stereotype.Service;
import scala.Tuple2;

import java.util.*;

/**
 * Spark推荐算法服务
 * 封装ALS协同过滤和内容推荐算法
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SparkRecService {

    private final SparkConfig sparkConfig;
    private final SparkProperties sparkProperties;

    // MongoDB集合名
    private static final String USER_REC_COLLECTION = "user_rec";
    private static final String PRODUCT_REC_COLLECTION = "product_rec";
    private static final String CONTENT_REC_COLLECTION = "content_product_rec";
    private static final String JAVA17_MODULE_OPTIONS =
            "--add-exports=java.base/sun.nio.ch=ALL-UNNAMED " +
            "--add-opens=java.base/java.nio=ALL-UNNAMED " +
            "--add-opens=java.base/java.lang=ALL-UNNAMED " +
            "--add-opens=java.base/java.util=ALL-UNNAMED";
    private static final String COMMON_JAVA_OPTIONS =
            JAVA17_MODULE_OPTIONS + " -XX:+UseG1GC -XX:MaxDirectMemorySize=512m";
    private static final String DIRECT_BUFFER_ERROR_MARKER = "sun.nio.ch.DirectBuffer";

    /**
     * 执行完整的推荐计算（ALS + 内容推荐）
     */
    public ComputeResultDTO computeAll(ComputeRequestDTO request) {
        long startTime = System.currentTimeMillis();
        log.info("开始执行推荐计算...");

        // 使用请求参数或默认配置
        String sparkCores = request.getSparkCores() != null ? request.getSparkCores() : sparkConfig.getCores();
        String mongoUri = request.getMongoUri() != null ? request.getMongoUri() : sparkConfig.getMongo().getUri();
        String mongoDb = request.getMongoDb() != null ? request.getMongoDb() : sparkConfig.getMongo().getDb();
        String mysqlUrl = request.getMysqlUrl() != null ? request.getMysqlUrl() : sparkConfig.getMysql().getUrl();
        String mysqlUser = request.getMysqlUser() != null ? request.getMysqlUser() : sparkConfig.getMysql().getUser();
        String mysqlPassword = request.getMysqlPassword() != null ? request.getMysqlPassword() : sparkConfig.getMysql().getPassword();

        SparkSession spark = null;
        try {
            spark = createSparkSession(sparkCores, "RecSparkService");

            // 1. 加载评分数据
            log.info("[1/4] 加载用户评分数据...");
            JavaRDD<Row> ratingRDD = loadRatingsFromMySQL(spark, mysqlUrl, mysqlUser, mysqlPassword);
            long totalRatings = ratingRDD.count();
            long uniqueUsers = ratingRDD.map(r -> r.getLong(0)).distinct().count();
            long uniqueProducts = ratingRDD.map(r -> r.getLong(1)).distinct().count();
            log.info("总评分数: {}, 用户数: {}, 商品数: {}", totalRatings, uniqueUsers, uniqueProducts);

            if (totalRatings == 0) {
                return ComputeResultDTO.fail("没有评分数据，无法训练模型");
            }

            // 2. 训练ALS模型并生成推荐
            log.info("[2/4] 训练ALS模型...");
            MatrixFactorizationModel model = trainALSModel(ratingRDD);

            log.info("[3/4] 生成用户推荐列表...");
            long userRecCount = generateUserRecommendations(spark, model, ratingRDD, mongoUri, mongoDb);

            log.info("[4/4] 生成商品相似度矩阵...");
            long productRecCount = generateProductSimilarities(spark, model, mongoUri, mongoDb);

            // 3. 内容推荐
            log.info("执行基于内容的推荐计算...");
            long contentRecCount = computeContentBased(spark, mysqlUrl, mysqlUser, mysqlPassword, mongoUri, mongoDb);

            long costTime = System.currentTimeMillis() - startTime;
            log.info("推荐计算完成! 耗时: {}ms", costTime);

            return ComputeResultDTO.success(
                    "推荐计算完成",
                    userRecCount,
                    productRecCount,
                    contentRecCount,
                    costTime
            );

        } catch (Exception e) {
            log.error("推荐计算失败", e);
            return ComputeResultDTO.fail("推荐计算失败: " + e.getMessage());
        } finally {
            if (spark != null) {
                spark.stop();
            }
        }
    }

    /**
     * 仅执行ALS推荐计算
     */
    public ComputeResultDTO computeALS(ComputeRequestDTO request) {
        long startTime = System.currentTimeMillis();
        log.info("开始执行ALS推荐计算...");

        String sparkCores = request.getSparkCores() != null ? request.getSparkCores() : sparkConfig.getCores();
        String mongoUri = request.getMongoUri() != null ? request.getMongoUri() : sparkConfig.getMongo().getUri();
        String mongoDb = request.getMongoDb() != null ? request.getMongoDb() : sparkConfig.getMongo().getDb();
        String mysqlUrl = request.getMysqlUrl() != null ? request.getMysqlUrl() : sparkConfig.getMysql().getUrl();
        String mysqlUser = request.getMysqlUser() != null ? request.getMysqlUser() : sparkConfig.getMysql().getUser();
        String mysqlPassword = request.getMysqlPassword() != null ? request.getMysqlPassword() : sparkConfig.getMysql().getPassword();

        SparkSession spark = null;
        try {
            spark = createSparkSession(sparkCores, "ALSRecommendation");

            JavaRDD<Row> ratingRDD = loadRatingsFromMySQL(spark, mysqlUrl, mysqlUser, mysqlPassword);
            MatrixFactorizationModel model = trainALSModel(ratingRDD);

            long userRecCount = generateUserRecommendations(spark, model, ratingRDD, mongoUri, mongoDb);
            long productRecCount = generateProductSimilarities(spark, model, mongoUri, mongoDb);

            long costTime = System.currentTimeMillis() - startTime;
            return ComputeResultDTO.success("ALS推荐计算完成", userRecCount, productRecCount, 0L, costTime);

        } catch (Exception e) {
            log.error("ALS推荐计算失败", e);
            return ComputeResultDTO.fail("ALS推荐计算失败: " + e.getMessage());
        } finally {
            if (spark != null) {
                spark.stop();
            }
        }
    }

    /**
     * 仅执行内容推荐计算
     */
    public ComputeResultDTO computeContentBased(ComputeRequestDTO request) {
        long startTime = System.currentTimeMillis();
        log.info("开始执行内容推荐计算...");

        String sparkCores = request.getSparkCores() != null ? request.getSparkCores() : sparkConfig.getCores();
        String mongoUri = request.getMongoUri() != null ? request.getMongoUri() : sparkConfig.getMongo().getUri();
        String mongoDb = request.getMongoDb() != null ? request.getMongoDb() : sparkConfig.getMongo().getDb();
        String mysqlUrl = request.getMysqlUrl() != null ? request.getMysqlUrl() : sparkConfig.getMysql().getUrl();
        String mysqlUser = request.getMysqlUser() != null ? request.getMysqlUser() : sparkConfig.getMysql().getUser();
        String mysqlPassword = request.getMysqlPassword() != null ? request.getMysqlPassword() : sparkConfig.getMysql().getPassword();

        SparkSession spark = null;
        try {
            spark = createSparkSession(sparkCores, "ContentBasedRecommendation");

            long contentRecCount = computeContentBased(spark, mysqlUrl, mysqlUser, mysqlPassword, mongoUri, mongoDb);

            long costTime = System.currentTimeMillis() - startTime;
            return ComputeResultDTO.success("内容推荐计算完成", 0L, 0L, contentRecCount, costTime);

        } catch (Exception e) {
            log.error("内容推荐计算失败", e);
            return ComputeResultDTO.fail("内容推荐计算失败: " + e.getMessage());
        } finally {
            if (spark != null) {
                spark.stop();
            }
        }
    }

    /**
     * 从MySQL加载评分数据
     */
    private JavaRDD<Row> loadRatingsFromMySQL(SparkSession spark, String url, String user, String password) {
        Dataset<Row> ratingsDF = spark.read()
                .format("jdbc")
                .option("url", url)
                .option("dbtable", "user_product_rating")
                .option("user", user)
                .option("password", password)
                .option("driver", "com.mysql.cj.jdbc.Driver")
                .load();

        return ratingsDF.select("user_id", "product_id", "score")
                .javaRDD()
                .cache();
    }

    private SparkSession createSparkSession(String sparkCores, String appName) {
        String hdfsDefaultFs = sparkConfig.getHadoop() != null ? sparkConfig.getHadoop().getDefaultFs() : null;
        initWindowsHadoopHomeIfNeeded(hdfsDefaultFs);
        String warehouseDir = "file:///tmp/spark-warehouse";
        if (hdfsDefaultFs != null && !hdfsDefaultFs.isBlank()) {
            warehouseDir = hdfsDefaultFs + "/spark-warehouse";
        }
        SparkConf conf = new SparkConf()
                .setMaster(sparkCores)
                .setAppName(appName)
                .set("spark.sql.warehouse.dir", warehouseDir)
                .set("spark.driver.memory", "2g")
                .set("spark.executor.memory", "2g")
                .set("spark.serializer", "org.apache.spark.serializer.JavaSerializer")
                .set("spark.driver.extraJavaOptions", COMMON_JAVA_OPTIONS)
                .set("spark.executor.extraJavaOptions", COMMON_JAVA_OPTIONS)
                .set("spark.sql.adaptive.enabled", "false")
                .set("spark.sql.adaptive.coalescePartitions.enabled", "false")
                .set("spark.ui.enabled", "false")
                .set("spark.hadoop.fs.file.impl", "org.apache.hadoop.fs.RawLocalFileSystem")
                .set("spark.hadoop.io.native.lib.available", "false");
        if (hdfsDefaultFs != null && !hdfsDefaultFs.isBlank()) {
            conf.set("spark.hadoop.fs.defaultFS", hdfsDefaultFs);
            conf.set("spark.hadoop.dfs.client.use.datanode.hostname", "true");
        }

        try {
            return SparkSession.builder()
                    .config(conf)
                    .getOrCreate();
        } catch (IllegalAccessError e) {
            if (e.getMessage() != null && e.getMessage().contains(DIRECT_BUFFER_ERROR_MARKER)) {
                throw new IllegalStateException("当前进程缺少JDK17模块参数，请在rec-spark启动VM参数中添加: " + JAVA17_MODULE_OPTIONS, e);
            }
            throw e;
        }
    }

    private void initWindowsHadoopHomeIfNeeded(String hdfsDefaultFs) {
        if (!isWindows()) {
            return;
        }
        if (sparkConfig.getHadoop() != null && !sparkConfig.getHadoop().isWindowsInitHome()) {
            System.clearProperty("hadoop.home.dir");
            System.clearProperty("HADOOP_HOME");
            return;
        }
        if (isRemoteHdfs(hdfsDefaultFs)) {
            System.clearProperty("hadoop.home.dir");
            System.clearProperty("HADOOP_HOME");
            return;
        }
    }

    private boolean isRemoteHdfs(String hdfsDefaultFs) {
        return hdfsDefaultFs != null && !hdfsDefaultFs.isBlank() && hdfsDefaultFs.startsWith("hdfs://");
    }

    private boolean isWindows() {
        String os = System.getProperty("os.name");
        return os != null && os.toLowerCase(Locale.ROOT).contains("win");
    }

    /**
     * 训练ALS模型
     */
    private MatrixFactorizationModel trainALSModel(JavaRDD<Row> ratingRDD) {
        JavaRDD<Rating> trainData = ratingRDD.map(row -> {
            int userId = (int) row.getLong(0);
            int productId = (int) row.getLong(1);
            Number scoreValue = (Number) row.get(2);
            double score = scoreValue == null ? 0.0 : scoreValue.doubleValue();
            return new Rating(userId, productId, score);
        });

        int rank = sparkProperties.getAls().getRank();
        int iterations = sparkProperties.getAls().getIterations();
        double lambda = sparkProperties.getAls().getLambda();

        log.info("ALS参数: rank={}, iterations={}, lambda={}", rank, iterations, lambda);

        return ALS.train(trainData.rdd(), rank, iterations, lambda);
    }

    /**
     * 生成用户推荐列表
     */
    private long generateUserRecommendations(SparkSession spark, MatrixFactorizationModel model,
                                             JavaRDD<Row> ratingRDD, String mongoUri, String mongoDb) {
        int maxRecs = sparkProperties.getRec().getUserMaxRecommendations();

        // 使用模型自带的recommendProductsForUsers进行推荐，避免笛卡尔积导致的OOM
        List<Document> userRecs = model.recommendProductsForUsers(maxRecs).toJavaRDD()
                .map(tuple -> {
                    Integer userId = (Integer) tuple._1();
                    Rating[] ratings = tuple._2();

                    List<Document> recs = new ArrayList<>();
                    for (Rating r : ratings) {
                        recs.add(new Document("productId", (long) r.product())
                                .append("score", r.rating()));
                    }
                    return new Document("userId", userId.longValue()).append("recs", recs);
                })
                .collect();

        // 保存到MongoDB
        saveToMongoDB(userRecs, mongoUri, mongoDb, USER_REC_COLLECTION);

        return userRecs.size();
    }

    /**
     * 生成商品相似度矩阵
     */
    private long generateProductSimilarities(SparkSession spark, MatrixFactorizationModel model,
                                             String mongoUri, String mongoDb) {
        // 获取商品特征向量
        Map<Integer, double[]> productFeatures = new HashMap<>();
        List<Tuple2<Object, double[]>> featuresList = model.productFeatures().toJavaRDD().collect();
        for (Tuple2<Object, double[]> tuple : featuresList) {
            productFeatures.put((Integer) tuple._1(), tuple._2());
        }

        double threshold = sparkProperties.getRec().getSimilarityThreshold();
        int maxRecs = sparkProperties.getRec().getProductMaxRecommendations();

        List<Document> productRecs = new ArrayList<>();
        for (Map.Entry<Integer, double[]> entry1 : productFeatures.entrySet()) {
            int productId = entry1.getKey();
            DoubleMatrix vec1 = new DoubleMatrix(entry1.getValue());

            // 使用优先队列(小顶堆)来维护Top K个相似商品，避免存储过多数据导致OOM
            PriorityQueue<Document> topKQueue = new PriorityQueue<>(
                    Comparator.comparingDouble(doc -> doc.getDouble("score"))
            );

            for (Map.Entry<Integer, double[]> entry2 : productFeatures.entrySet()) {
                if (entry1.getKey().equals(entry2.getKey())) continue;

                DoubleMatrix vec2 = new DoubleMatrix(entry2.getValue());
                double sim = cosineSimilarity(vec1, vec2);

                if (sim > threshold) {
                    Document doc = new Document("productId", (long) entry2.getKey()).append("score", sim);
                    if (topKQueue.size() < maxRecs) {
                        topKQueue.offer(doc);
                    } else if (sim > topKQueue.peek().getDouble("score")) {
                        topKQueue.poll();
                        topKQueue.offer(doc);
                    }
                }
            }

            // 从优先队列取出结果并按得分降序排序
            List<Document> similarities = new ArrayList<>(topKQueue);
            similarities.sort((a, b) -> Double.compare(b.getDouble("score"), a.getDouble("score")));

            productRecs.add(new Document("productId", (long) productId).append("recs", similarities));
        }

        saveToMongoDB(productRecs, mongoUri, mongoDb, PRODUCT_REC_COLLECTION);

        return productRecs.size();
    }

    /**
     * 计算基于内容的推荐
     */
    private long computeContentBased(SparkSession spark, String mysqlUrl, String mysqlUser,
                                     String mysqlPassword, String mongoUri, String mongoDb) {
        // 从MySQL加载商品数据
        Dataset<Row> productDF = spark.read()
                .format("jdbc")
                .option("url", mysqlUrl)
                .option("dbtable", "amazon_product")
                .option("user", mysqlUser)
                .option("password", mysqlPassword)
                .option("driver", "com.mysql.cj.jdbc.Driver")
                .load()
                .select("id", "product_title", "product_category")
                .filter("status = 1 AND del_flag = '0'");

        // 简化的内容推荐：基于类别匹配
        List<Row> products = productDF.collectAsList();
        int maxRecs = sparkProperties.getRec().getProductMaxRecommendations();

        // 优化计算：按类别对商品进行预分组，避免O(N^2)的嵌套循环导致OOM
        Map<String, List<Long>> categoryProducts = new HashMap<>();
        for (Row product : products) {
            String category = product.getString(2);
            if (category != null) {
                categoryProducts.computeIfAbsent(category, k -> new ArrayList<>()).add(product.getLong(0));
            }
        }

        List<Document> contentRecs = new ArrayList<>();
        for (Row product : products) {
            long productId = product.getLong(0);
            String category = product.getString(2);

            List<Document> similarProducts = new ArrayList<>();
            if (category != null && categoryProducts.containsKey(category)) {
                List<Long> sameCategory = categoryProducts.get(category);
                int count = 0;
                for (Long otherId : sameCategory) {
                    if (otherId != productId) {
                        similarProducts.add(new Document("productId", otherId).append("score", 1.0));
                        count++;
                        if (count >= maxRecs) {
                            break;
                        }
                    }
                }
            }

            contentRecs.add(new Document("productId", productId).append("recs", similarProducts));
        }

        saveToMongoDB(contentRecs, mongoUri, mongoDb, CONTENT_REC_COLLECTION);

        return contentRecs.size();
    }

    /**
     * 计算余弦相似度
     */
    private double cosineSimilarity(DoubleMatrix vec1, DoubleMatrix vec2) {
        return vec1.dot(vec2) / (vec1.norm2() * vec2.norm2());
    }

    /**
     * 保存数据到MongoDB
     */
    private void saveToMongoDB(List<Document> documents, String uri, String db, String collection) {
        try (MongoClient mongoClient = MongoClients.create(uri)) {
            MongoDatabase database = mongoClient.getDatabase(db);
            MongoCollection<Document> coll = database.getCollection(collection);

            // 清空集合并插入新数据
            coll.deleteMany(new Document());
            if (!documents.isEmpty()) {
                coll.insertMany(documents);
            }
        }
    }
}
