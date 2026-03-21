package com.rec.spark.online

import com.mongodb.casbah.Imports.{MongoClient, MongoClientURI, MongoDBObject}
import com.rec.spark.domain._
import org.apache.kafka.common.serialization.StringDeserializer
import org.apache.spark.SparkConf
import org.apache.spark.sql.SparkSession
import org.apache.spark.streaming.kafka010.{ConsumerStrategies, KafkaUtils, LocationStrategies}
import org.apache.spark.streaming.{Seconds, StreamingContext}
import redis.clients.jedis.Jedis

/**
 * 实时推荐算法 - Spark Streaming
 * 基于用户实时行为计算推荐
 */
object OnlineRecommendation {
  
  val MONGODB_RATING_COLLECTION = "user_product_ratings"
  val PRODUCT_REC_COLLECTION = "product_rec"
  val STREAM_REC_COLLECTION = "stream_rec"
  
  val USER_MAX_RATINGS = 20      // 用户最近评分数量
  val MAX_CANDIDATE_PRODUCTS = 20 // 候选商品数量
  val RECOMMENDATION_COUNT = 10   // 推荐数量
  val SIMILARITY_THRESHOLD = 0.4  // 相似度阈值
  
  // 默认配置
  val defaultConfig = Map(
    "spark.cores" -> "local[*]",
    "mongo.uri" -> "mongodb://192.168.31.94:27017/rec_db",
    "mongo.db" -> "rec_db",
    "kafka.brokers" -> "192.168.31.94:9092",
    "kafka.topic" -> "user-behavior",
    "kafka.group" -> "recommendation",
    "redis.host" -> "192.168.31.94",
    "redis.port" -> "6379"
  )

  def main(args: Array[String]): Unit = {
    // 解析命令行参数
    val config = parseArgs(args, defaultConfig)
    
    println("=" * 60)
    println("实时推荐算法 - Spark Streaming")
    println("=" * 60)
    println(s"MongoDB: ${config("mongo.uri")}")
    println(s"Kafka: ${config("kafka.brokers")}")
    println(s"Redis: ${config("redis.host")}:${config("redis.port")}")
    
    // 创建Spark配置
    val sparkConf = new SparkConf()
      .setMaster(config("spark.cores"))
      .setAppName("OnlineRecommendation")
      .set("spark.sql.warehouse.dir", "file:///tmp/spark-warehouse")
    
    // 创建Spark Session和Streaming Context
    val spark = SparkSession.builder()
      .config(sparkConf)
      .getOrCreate()
    
    val sc = spark.sparkContext
    val ssc = new StreamingContext(sc, Seconds(2))
    
    import spark.implicits._
    
    implicit val mongoConfig = MongoConfig(config("mongo.uri"), config("mongo.db"))
    
    try {
      // 加载商品相似度矩阵（广播变量）
      println("\n[1/2] 加载商品相似度矩阵...")
      val simProductMatrix = loadSimilarityMatrix(spark, mongoConfig)
      val simProductMatrixBC = sc.broadcast(simProductMatrix)
      println(s"  加载了 ${simProductMatrix.size} 个商品的相似度数据")
      
      // 创建Kafka流
      println("\n[2/2] 启动Kafka流处理...")
      println(s"  Topic: ${config("kafka.topic")}")
      println(s"  Group: ${config("kafka.group")}")
      
      val kafkaParams = Map[String, Object](
        "bootstrap.servers" -> config("kafka.brokers"),
        "key.deserializer" -> classOf[StringDeserializer],
        "value.deserializer" -> classOf[StringDeserializer],
        "group.id" -> config("kafka.group"),
        "auto.offset.reset" -> "latest",
        "enable.auto.commit" -> (true: java.lang.Boolean)
      )
      
      val kafkaStream = KafkaUtils.createDirectStream[String, String](
        ssc,
        LocationStrategies.PreferConsistent,
        ConsumerStrategies.Subscribe[String, String](Array(config("kafka.topic")), kafkaParams)
      )
      
      // 解析评分流: userId|productId|score|timestamp
      val ratingStream = kafkaStream.map { record =>
        val parts = record.value().split("\\|")
        if (parts.length >= 4) {
          (parts(0).toInt, parts(1).toInt, parts(2).toDouble, parts(3).toLong)
        } else {
          (0, 0, 0.0, 0L)
        }
      }.filter(_._1 > 0)
      
      // 处理每个RDD
      ratingStream.foreachRDD { rdd =>
        rdd.foreach { case (userId, productId, score, timestamp) =>
          println(s"处理用户行为: userId=$userId, productId=$productId, score=$score")
          
          try {
            // 1. 获取用户最近评分
            val userRecentRatings = getUserRecentRatings(
              USER_MAX_RATINGS,
              userId,
              config("redis.host"),
              config("redis.port")
            )
            
            // 2. 获取候选商品
            val candidateProducts = getCandidateProducts(
              MAX_CANDIDATE_PRODUCTS,
              productId,
              userId,
              simProductMatrixBC.value,
              mongoConfig
            )
            
            // 3. 计算推荐得分
            val recommendations = computeProductScores(
              candidateProducts,
              userRecentRatings,
              simProductMatrixBC.value
            )
            
            // 4. 保存到MongoDB
            saveRecommendations(userId, recommendations, mongoConfig)
            
            println(s"为用户 $userId 生成 ${recommendations.length} 条实时推荐")
            
          } catch {
            case e: Exception =>
              println(s"处理用户 $userId 时出错: ${e.getMessage}")
              e.printStackTrace()
          }
        }
      }
      
      println("\n" + "=" * 60)
      println("实时推荐服务已启动，等待用户行为数据...")
      println("按Ctrl+C停止服务")
      println("=" * 60)
      
      ssc.start()
      ssc.awaitTermination()
      
    } catch {
      case e: Exception =>
        println(s"启动失败: ${e.getMessage}")
        e.printStackTrace()
    } finally {
      spark.stop()
    }
  }
  
  /**
   * 加载商品相似度矩阵
   */
  def loadSimilarityMatrix(
    spark: SparkSession,
    mongoConfig: MongoConfig
  ): scala.collection.Map[Int, scala.collection.immutable.Map[Int, Double]] = {
    import spark.implicits._
    
    spark.read
      .option("uri", mongoConfig.uri)
      .option("collection", PRODUCT_REC_COLLECTION)
      .format("com.mongodb.spark.sql")
      .load()
      .as[ProductRecs]
      .rdd
      .map { recs =>
        (recs.productId.toInt, recs.recs.map(r => (r.productId.toInt, r.score)).toMap)
      }
      .collectAsMap()
  }
  
  /**
   * 获取用户最近评分
   */
  def getUserRecentRatings(
    num: Int,
    userId: Int,
    redisHost: String,
    redisPort: String
  ): Array[(Int, Double)] = {
    var jedis: Jedis = null
    try {
      jedis = new Jedis(redisHost, redisPort.toInt)
      val key = s"rec:rating:user:$userId"
      
      // 从Redis列表获取评分数据
      val ratings = jedis.lrange(key, 0, num - 1)
      
      import scala.collection.JavaConverters._
      ratings.asScala
        .map { item =>
          val parts = item.split(":")
          if (parts.length >= 2) {
            (parts(0).trim.toInt, parts(1).trim.toDouble)
          } else {
            (0, 0.0)
          }
        }
        .filter(_._1 > 0)
        .toArray
    } finally {
      if (jedis != null) {
        jedis.close()
      }
    }
  }
  
  /**
   * 获取候选商品
   */
  def getCandidateProducts(
    num: Int,
    productId: Int,
    userId: Int,
    simProducts: scala.collection.Map[Int, scala.collection.immutable.Map[Int, Double]],
    mongoConfig: MongoConfig
  )(implicit mongoClient: MongoClient): Array[Int] = {
    // 获取当前商品的相似商品
    val similarProducts = simProducts.get(productId) match {
      case Some(sims) => sims.toArray
      case None => Array.empty[(Int, Double)]
    }
    
    // 获取用户已评分的商品
    val ratedProducts = getUserRatedProducts(userId, mongoConfig)
    
    // 过滤已评分商品，按相似度排序
    similarProducts
      .filter { case (pid, _) => !ratedProducts.contains(pid) }
      .sortBy(-_._2)
      .take(num)
      .map(_._1)
  }
  
  /**
   * 获取用户已评分的商品
   */
  def getUserRatedProducts(
    userId: Int,
    mongoConfig: MongoConfig
  )(implicit mongoClient: MongoClient): Set[Int] = {
    val db = mongoClient(mongoConfig.db)
    val collection = db(MONGODB_RATING_COLLECTION)
    
    collection.find(MongoDBObject("userId" -> userId))
      .map(_.get("productId").toString.toInt)
      .toSet
  }
  
  /**
   * 计算商品推荐得分
   */
  def computeProductScores(
    candidateProducts: Array[Int],
    userRecentRatings: Array[(Int, Double)],
    simProducts: scala.collection.Map[Int, scala.collection.immutable.Map[Int, Double]]
  ): Array[(Int, Double)] = {
    val scores = scala.collection.mutable.ArrayBuffer[(Int, Double)]()
    val increMap = scala.collection.mutable.HashMap[Int, Int]()
    val decreMap = scala.collection.mutable.HashMap[Int, Int]()
    
    // 计算每个候选商品的得分
    for {
      candidate <- candidateProducts
      (ratedProduct, rating) <- userRecentRatings
    } {
      val simScore = getProductSimilarity(candidate, ratedProduct, simProducts)
      
      if (simScore > SIMILARITY_THRESHOLD) {
        scores += ((candidate, simScore * rating))
        
        if (rating > 3) {
          increMap(candidate) = increMap.getOrElse(candidate, 0) + 1
        } else {
          decreMap(candidate) = decreMap.getOrElse(candidate, 0) + 1
        }
      }
    }
    
    // 聚合得分并应用增强/惩罚
    scores.groupBy(_._1)
      .map { case (productId, scoreList) =>
        val avgScore = scoreList.map(_._2).sum / scoreList.length
        val enhancement = log(increMap.getOrElse(productId, 1))
        val penalty = log(decreMap.getOrElse(productId, 1))
        (productId, avgScore + enhancement - penalty)
      }
      .toArray
      .sortBy(-_._2)
      .take(RECOMMENDATION_COUNT)
  }
  
  /**
   * 获取商品相似度
   */
  def getProductSimilarity(
    product1: Int,
    product2: Int,
    simProducts: scala.collection.Map[Int, scala.collection.immutable.Map[Int, Double]]
  ): Double = {
    simProducts.get(product1) match {
      case Some(sims) => sims.getOrElse(product2, 0.0)
      case None => 0.0
    }
  }
  
  /**
   * 对数函数（以10为底）
   */
  def log(m: Int): Double = {
    if (m <= 0) 0.0
    else math.log(m) / math.log(10)
  }
  
  /**
   * 保存推荐结果到MongoDB
   */
  def saveRecommendations(
    userId: Int,
    recommendations: Array[(Int, Double)],
    mongoConfig: MongoConfig
  )(implicit mongoClient: MongoClient): Unit = {
    val db = mongoClient(mongoConfig.db)
    val collection = db(STREAM_REC_COLLECTION)
    
    // 删除旧推荐
    collection.findAndRemove(MongoDBObject("userId" -> userId))
    
    // 插入新推荐
    val recsList = recommendations.map { case (pid, score) =>
      MongoDBObject("productId" -> pid, "score" -> score)
    }
    
    collection.insert(MongoDBObject(
      "userId" -> userId,
      "recs" -> recsList.toList,
      "timestamp" -> System.currentTimeMillis()
    ))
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
        case "--kafka-brokers" =>
          i += 1
          if (i < args.length) config += ("kafka.brokers" -> args(i))
        case "--kafka-topic" =>
          i += 1
          if (i < args.length) config += ("kafka.topic" -> args(i))
        case "--kafka-group" =>
          i += 1
          if (i < args.length) config += ("kafka.group" -> args(i))
        case "--redis-host" =>
          i += 1
          if (i < args.length) config += ("redis.host" -> args(i))
        case "--redis-port" =>
          i += 1
          if (i < args.length) config += ("redis.port" -> args(i))
        case _ =>
          println(s"未知参数: ${args(i)}")
      }
      i += 1
    }
    config
  }
  
  // 隐式MongoClient
  implicit lazy val mongoClient: MongoClient = {
    MongoClient(MongoClientURI(defaultConfig("mongo.uri")))
  }
}
