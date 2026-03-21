package com.rec.spark.offline

import com.rec.spark.domain._
import org.apache.spark.SparkConf
import org.apache.spark.ml.feature.{HashingTF, IDF, Tokenizer}
import org.apache.spark.ml.linalg.SparseVector
import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions.col
import org.jblas.DoubleMatrix

/**
 * 基于内容的推荐算法
 * 使用TF-IDF计算商品标题和类别的相似度
 */
object ContentBasedRecommendation {
  
  val CONTENT_REC_COLLECTION = "content_product_rec"
  val SIMILARITY_THRESHOLD = 0.4
  val MAX_RECOMMENDATIONS = 1000
  val NUM_FEATURES = 800
  
  // 默认配置
  val defaultConfig = Map(
    "spark.cores" -> "local[*]",
    "mongo.uri" -> "mongodb://192.168.31.94:27017/rec_db",
    "mongo.db" -> "rec_db",
    "mysql.url" -> "jdbc:mysql://192.168.31.94:3306/rec_db",
    "mysql.user" -> "root",
    "mysql.password" -> "Zhou_xi730428_ppwwdd"
  )

  def main(args: Array[String]): Unit = {
    // 解析命令行参数
    val config = parseArgs(args, defaultConfig)
    
    println("=" * 60)
    println("基于内容的推荐算法 - 离线计算")
    println("=" * 60)
    println(s"MongoDB URI: ${config("mongo.uri")}")
    println(s"MySQL URL: ${config("mysql.url")}")
    
    // 创建Spark配置
    val sparkConf = new SparkConf()
      .setMaster(config("spark.cores"))
      .setAppName("ContentBasedRecommendation")
      .set("spark.sql.warehouse.dir", "file:///tmp/spark-warehouse")
    
    // 创建Spark Session
    val spark = SparkSession.builder()
      .config(sparkConf)
      .getOrCreate()
    
    import spark.implicits._
    
    implicit val mongoConfig = MongoConfig(config("mongo.uri"), config("mongo.db"))
    val mysqlConfig = MySQLConfig(
      config("mysql.url"),
      config("mysql.user"),
      config("mysql.password")
    )
    
    try {
      // 从MySQL加载商品数据
      println("\n[1/4] 加载商品数据...")
      val productDF = loadProductsFromMySQL(spark, mysqlConfig)
      val productCount = productDF.count()
      println(s"  商品数量: $productCount")
      
      if (productCount == 0) {
        println("警告: 没有商品数据")
        return
      }
      
      // 构建商品内容特征
      println("\n[2/4] 构建商品内容特征...")
      val contentFeatures = buildContentFeatures(spark, productDF)
      
      // 计算商品相似度
      println("\n[3/4] 计算商品相似度...")
      val productRecs = computeSimilarities(spark, contentFeatures)
      
      // 保存到MongoDB
      println("\n[4/4] 保存推荐结果...")
      saveRecommendations(productRecs, mongoConfig)
      
      println("\n" + "=" * 60)
      println("基于内容的推荐计算完成!")
      println("=" * 60)
      
    } finally {
      spark.stop()
    }
  }
  
  /**
   * 从MySQL加载商品数据
   */
  def loadProductsFromMySQL(spark: SparkSession, mysqlConfig: MySQLConfig) = {
    import spark.implicits._
    
    spark.read
      .format("jdbc")
      .option("url", mysqlConfig.url)
      .option("dbtable", "amazon_product")
      .option("user", mysqlConfig.user)
      .option("password", mysqlConfig.password)
      .option("driver", mysqlConfig.driver)
      .load()
      .select(
        col("id").as("productId"),
        col("product_title").as("title"),
        col("product_category").as("category"),
        col("product_rating").as("rating"),
        col("total_reviews").as("totalReviews")
      )
      .filter(col("status") === 1 && col("del_flag") === "0")
      .na.fill("", Seq("title", "category"))
      .as[Product]
      .map { p =>
        // 组合标题和类别作为内容
        val content = s"${p.title} ${p.category}"
        (p.productId.toInt, content, p.category)
      }
      .toDF("productId", "content", "category")
      .cache()
  }
  
  /**
   * 构建内容特征（TF-IDF）
   */
  def buildContentFeatures(spark: SparkSession, productDF: org.apache.spark.sql.Dataset[org.apache.spark.sql.Row]) = {
    // 1. 分词
    val tokenizer = new Tokenizer()
      .setInputCol("content")
      .setOutputCol("words")
    
    val wordsData = tokenizer.transform(productDF)
    
    // 2. 计算词频（HashingTF）
    val hashingTF = new HashingTF()
      .setInputCol("words")
      .setOutputCol("rawFeatures")
      .setNumFeatures(NUM_FEATURES)
    
    val featurizedData = hashingTF.transform(wordsData)
    
    // 3. 计算TF-IDF
    val idf = new IDF()
      .setInputCol("rawFeatures")
      .setOutputCol("features")
    
    val idfModel = idf.fit(featurizedData)
    val rescaledData = idfModel.transform(featurizedData)
    
    // 转换为RDD格式
    rescaledData.select("productId", "features")
      .rdd
      .map { row =>
        val productId = row.getInt(0)
        val features = row.getAs[SparseVector](1).toArray
        (productId, new DoubleMatrix(features))
      }
      .cache()
  }
  
  /**
   * 计算商品相似度
   */
  def computeSimilarities(
    spark: SparkSession,
    productFeatures: org.apache.spark.rdd.RDD[(Int, DoubleMatrix)]
  ) = {
    import spark.implicits._
    
    // 计算所有商品对的余弦相似度
    productFeatures.cartesian(productFeatures)
      .filter { case (a, b) => a._1 != b._1 }
      .map { case (a, b) =>
        val simScore = cosineSimilarity(a._2, b._2)
        (a._1, (b._1, simScore))
      }
      .filter(_._2._2 > SIMILARITY_THRESHOLD)
      .groupByKey()
      .map { case (productId, recs) =>
        val topRecs = recs.toList
          .sortBy(-_._2)
          .take(MAX_RECOMMENDATIONS)
          .map(x => Recommendation(x._1, x._2))
        ProductRecs(productId, topRecs)
      }
      .toDF()
  }
  
  /**
   * 保存推荐结果到MongoDB
   */
  def saveRecommendations(
    productRecs: org.apache.spark.sql.DataFrame,
    mongoConfig: MongoConfig
  ): Unit = {
    productRecs.write
      .option("uri", mongoConfig.uri)
      .option("collection", CONTENT_REC_COLLECTION)
      .mode("overwrite")
      .format("com.mongodb.spark.sql")
      .save()
    
    val count = productRecs.count()
    println(s"  已保存 $count 个商品的内容推荐")
  }
  
  /**
   * 计算余弦相似度
   */
  def cosineSimilarity(vec1: DoubleMatrix, vec2: DoubleMatrix): Double = {
    vec1.dot(vec2) / (vec1.norm2() * vec2.norm2())
  }
  
  /**
   * 解析命令行参数
   */
  def parseArgs(args: Array[String], defaultConfig: Map[String, String]): Map[String, String] = {
    var config = defaultConfig
    var i = 0
    while (i < args.length) {
      args(i) match {
        case "--mongo-uri" =>
          i += 1
          if (i < args.length) config += ("mongo.uri" -> args(i))
        case "--mongo-db" =>
          i += 1
          if (i < args.length) config += ("mongo.db" -> args(i))
        case "--mysql-url" =>
          i += 1
          if (i < args.length) config += ("mysql.url" -> args(i))
        case "--mysql-user" =>
          i += 1
          if (i < args.length) config += ("mysql.user" -> args(i))
        case "--mysql-password" =>
          i += 1
          if (i < args.length) config += ("mysql.password" -> args(i))
        case _ =>
          println(s"未知参数: ${args(i)}")
      }
      i += 1
    }
    config
  }
}
