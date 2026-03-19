package com.rec.spark.domain

/**
 * 数据模型定义
 */

// 商品信息类
case class Product(
  productId: Long,
  title: String,
  category: String,
  rating: Double,
  totalReviews: Int
)

// 用户评分类
case class ProductRating(
  userId: Long,
  productId: Long,
  score: Double,
  timestamp: Int
)

// MongoDB配置类
case class MongoConfig(uri: String, db: String)

// MySQL配置类
case class MySQLConfig(
  url: String,
  user: String,
  password: String,
  driver: String = "com.mysql.cj.jdbc.Driver"
)

// 推荐对象
case class Recommendation(productId: Long, score: Double)

// 用户推荐列表
case class UserRecs(userId: Long, recs: Seq[Recommendation])

// 商品相似度列表
case class ProductRecs(productId: Long, recs: Seq[Recommendation])
