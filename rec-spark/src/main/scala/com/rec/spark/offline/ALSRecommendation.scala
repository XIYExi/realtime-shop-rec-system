package com.rec.spark.offline

import breeze.numerics.sqrt
import com.rec.spark.domain._
import org.apache.spark.SparkConf
import org.apache.spark.mllib.recommendation.{ALS, MatrixFactorizationModel, Rating}
import org.apache.spark.rdd.RDD
import org.apache.spark.sql.SparkSession
import org.jblas.DoubleMatrix

/**
 * ALS推荐算法 - 基于交替最小二乘法的协同过滤
 * 生成用户推荐列表和商品相似度矩阵
 */
object ALSRecommendation {
  
  val MONGODB_RATING_COLLECTION = "user_product_ratings"
  val USER_REC_COLLECTION = "user_rec"
  val PRODUCT_REC_COLLECTION = "product_rec"
  val USER_MAX_RECOMMENDATIONS = 1000
  val PRODUCT_MAX_RECOMMENDATIONS = 1000
  val SIMILARITY_THRESHOLD = 0.4
  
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
    println("ALS推荐算法 - 离线计算")
    println("=" * 60)
    println(s"MongoDB URI: ${config("mongo.uri")}")
    println(s"MySQL URL: ${config("mysql.url")}")
    
    // 创建Spark配置
    val sparkConf = new SparkConf()
      .setMaster(config("spark.cores"))
      .setAppName("ALSRecommendation")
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
      // 从MySQL加载评分数据
      println("\n[1/4] 加载用户评分数据...")
      val ratingRDD = loadRatingsFromMySQL(spark, mysqlConfig)
      
      val totalRatings = ratingRDD.count()
      val uniqueUsers = ratingRDD.map(_._1).distinct().count()
      val uniqueProducts = ratingRDD.map(_._2).distinct().count()
      
      println(s"  总评分数: $totalRatings")
      println(s"  用户数: $uniqueUsers")
      println(s"  商品数: $uniqueProducts")
      
      if (totalRatings == 0) {
        println("警告: 没有评分数据，无法训练模型")
        return
      }
      
      // 训练ALS模型
      println("\n[2/4] 训练ALS模型...")
      val model = trainALSModel(ratingRDD)
      
      // 生成用户推荐列表
      println("\n[3/4] 生成用户推荐列表...")
      generateUserRecommendations(spark, model, ratingRDD, mongoConfig)
      
      // 生成商品相似度矩阵
      println("\n[4/4] 生成商品相似度矩阵...")
      generateProductSimilarities(spark, model, mongoConfig)
      
      println("\n" + "=" * 60)
      println("ALS推荐计算完成!")
      println("=" * 60)
      
    } finally {
      spark.stop()
    }
  }
  
  /**
   * 从MySQL加载评分数据
   */
  def loadRatingsFromMySQL(spark: SparkSession, mysqlConfig: MySQLConfig): RDD[(Int, Int, Double)] = {
    val ratingsDF = spark.read
      .format("jdbc")
      .option("url", mysqlConfig.url)
      .option("dbtable", "user_product_rating")
      .option("user", mysqlConfig.user)
      .option("password", mysqlConfig.password)
      .option("driver", mysqlConfig.driver)
      .load()
    
    ratingsDF.select("user_id", "product_id", "score")
      .rdd
      .map(row => (
        row.getLong(0).toInt,
        row.getLong(1).toInt,
        row.getDouble(2)
      ))
      .cache()
  }
  
  /**
   * 训练ALS模型
   */
  def trainALSModel(ratingRDD: RDD[(Int, Int, Double)]): MatrixFactorizationModel = {
    // 转换为MLlib Rating格式
    val trainData = ratingRDD.map(x => Rating(x._1, x._2, x._3))
    
    // 模型参数
    val rank = 50          // 隐特征维度
    val iterations = 10    // 迭代次数
    val lambda = 0.01      // 正则化系数
    
    println(s"  参数: rank=$rank, iterations=$iterations, lambda=$lambda")
    
    // 训练模型
    val model = ALS.train(trainData, rank, iterations, lambda)
    
    // 计算RMSE
    val rmse = computeRMSE(model, trainData)
    println(s"  训练集RMSE: $rmse")
    
    model
  }
  
  /**
   * 计算RMSE
   */
  def computeRMSE(model: MatrixFactorizationModel, data: RDD[Rating]): Double = {
    val predictions = model.predict(data.map(x => (x.user, x.product)))
    val predictionsAndRatings = predictions
      .map(x => ((x.user, x.product), x.rating))
      .join(data.map(x => ((x.user, x.product), x.rating)))
      .values
    
    sqrt(predictionsAndRatings.map(x => (x._1 - x._2) * (x._1 - x._2)).mean())
  }
  
  /**
   * 生成用户推荐列表
   */
  def generateUserRecommendations(
    spark: SparkSession,
    model: MatrixFactorizationModel,
    ratingRDD: RDD[(Int, Int, Double)],
    mongoConfig: MongoConfig
  ): Unit = {
    import spark.implicits._
    
    // 获取所有用户和商品
    val userRDD = ratingRDD.map(_._1).distinct()
    val productRDD = ratingRDD.map(_._2).distinct()
    
    // 生成所有用户-商品组合
    val userProducts = userRDD.cartesian(productRDD)
    
    // 预测评分
    val predictions = model.predict(userProducts)
      .filter(_.rating > 0)
      .map(rating => (rating.user, (rating.product, rating.rating)))
    
    // 按用户分组，取TopN
    val userRecs = predictions
      .groupByKey()
      .map { case (userId, recs) =>
        val topRecs = recs.toList
          .sortBy(-_._2)
          .take(USER_MAX_RECOMMENDATIONS)
          .map(x => Recommendation(x._1, x._2))
        UserRecs(userId, topRecs)
      }
      .toDF()
    
    // 保存到MongoDB
    userRecs.write
      .option("uri", mongoConfig.uri)
      .option("collection", USER_REC_COLLECTION)
      .mode("overwrite")
      .format("com.mongodb.spark.sql")
      .save()
    
    val count = userRecs.count()
    println(s"  已生成 $count 个用户的推荐列表")
  }
  
  /**
   * 生成商品相似度矩阵
   */
  def generateProductSimilarities(
    spark: SparkSession,
    model: MatrixFactorizationModel,
    mongoConfig: MongoConfig
  ): Unit = {
    import spark.implicits._
    
    // 获取商品特征向量
    val productFeatures = model.productFeatures
      .map { case (productId, features) =>
        (productId, new DoubleMatrix(features))
      }
    
    // 计算商品间余弦相似度
    val productRecs = productFeatures.cartesian(productFeatures)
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
          .take(PRODUCT_MAX_RECOMMENDATIONS)
          .map(x => Recommendation(x._1, x._2))
        ProductRecs(productId, topRecs)
      }
      .toDF()
    
    // 保存到MongoDB
    productRecs.write
      .option("uri", mongoConfig.uri)
      .option("collection", PRODUCT_REC_COLLECTION)
      .mode("overwrite")
      .format("com.mongodb.spark.sql")
      .save()
    
    val count = productRecs.count()
    println(s"  已生成 $count 个商品的相似度列表")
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
