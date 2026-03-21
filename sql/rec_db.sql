/*
 Navicat Premium Dump SQL

 Source Server         : 192.168.31.94_3306
 Source Server Type    : MySQL
 Source Server Version : 50744 (5.7.44)
 Source Host           : 192.168.31.94:3306
 Source Schema         : rec_db

 Target Server Type    : MySQL
 Target Server Version : 50744 (5.7.44)
 File Encoding         : 65001

 Date: 19/03/2026 18:26:36
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for amazon_product
-- ----------------------------
DROP TABLE IF EXISTS `amazon_product`;
CREATE TABLE `amazon_product`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '商品ID（自增）',
  `product_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '商品原始标识（从URL提取）',
  `product_title` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '商品标题',
  `product_rating` decimal(3, 1) NULL DEFAULT NULL COMMENT '商品评分（1-5）',
  `total_reviews` int(11) NULL DEFAULT 0 COMMENT '总评论数',
  `purchased_last_month` int(11) NULL DEFAULT 0 COMMENT '上月购买量',
  `discounted_price` decimal(10, 2) NULL DEFAULT NULL COMMENT '折扣后价格',
  `original_price` decimal(10, 2) NULL DEFAULT NULL COMMENT '原价',
  `is_best_seller` tinyint(4) NULL DEFAULT 0 COMMENT '是否畅销：0=否，1=是',
  `is_sponsored` tinyint(4) NULL DEFAULT 0 COMMENT '是否赞助：0=否，1=是',
  `has_coupon` tinyint(4) NULL DEFAULT 0 COMMENT '是否有优惠券：0=否，1=是',
  `buy_box_availability` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '购买框可用性',
  `delivery_date` date NULL DEFAULT NULL COMMENT '预计送达日期',
  `sustainability_tags` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '可持续性标签',
  `product_image_url` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '商品图片URL',
  `product_page_url` varchar(1024) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '商品页面URL',
  `data_collected_at` datetime NULL DEFAULT NULL COMMENT '数据收集时间',
  `product_category` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '商品类别',
  `discount_percentage` decimal(5, 2) NULL DEFAULT NULL COMMENT '折扣百分比',
  `views` bigint(20) NULL DEFAULT 0 COMMENT '浏览量（用于推荐算法）',
  `status` tinyint(4) NULL DEFAULT 1 COMMENT '状态：0=下架，1=上架',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '0' COMMENT '删除标记：0=正常，2=已删除',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_product_id`(`product_id`) USING BTREE,
  INDEX `idx_category`(`product_category`) USING BTREE,
  INDEX `idx_rating`(`product_rating`) USING BTREE,
  INDEX `idx_price`(`discounted_price`) USING BTREE,
  INDEX `idx_best_seller`(`is_best_seller`) USING BTREE,
  FULLTEXT INDEX `ft_title`(`product_title`)
) ENGINE = InnoDB AUTO_INCREMENT = 42676 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = 'Amazon商品主表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for product_rate
-- ----------------------------
DROP TABLE IF EXISTS `product_rate`;
CREATE TABLE `product_rate`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `product_id` bigint(20) NOT NULL COMMENT '商品ID',
  `rate` decimal(20, 10) NULL DEFAULT 0.0000000000 COMMENT '综合评分（基于销量、评分、评论数计算）',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_product_id`(`product_id`) USING BTREE,
  INDEX `idx_rate`(`rate`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 65536 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '商品综合评分表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for sys_user
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '用户名',
  `password` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '密码（BCrypt 加密）',
  `nickname` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '昵称',
  `roles` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'ROLE_USER' COMMENT '角色（逗号分隔）',
  `status` tinyint(4) NULL DEFAULT 1 COMMENT '状态：0=禁用，1=启用',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_username`(`username`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '系统用户表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for user_product_rating
-- ----------------------------
DROP TABLE IF EXISTS `user_product_rating`;
CREATE TABLE `user_product_rating`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `product_id` bigint(20) NOT NULL COMMENT '商品ID（关联amazon_product表）',
  `score` decimal(3, 1) NOT NULL COMMENT '评分（1-5）',
  `timestamp` int(11) NULL DEFAULT 0 COMMENT '时间戳',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_product`(`user_id`, `product_id`) USING BTREE,
  INDEX `idx_user_id`(`user_id`) USING BTREE,
  INDEX `idx_product_id`(`product_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2707 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '用户商品评分表' ROW_FORMAT = Dynamic;

SET FOREIGN_KEY_CHECKS = 1;
