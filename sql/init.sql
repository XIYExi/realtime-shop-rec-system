-- ============================================================
-- aws-rec-boot 数据库初始化脚本
-- 数据库：rec_db
-- ============================================================

CREATE DATABASE IF NOT EXISTS `rec_db` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `rec_db`;

-- ------------------------------------------------------------
-- 会议主表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `meeting` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '会议ID',
    `title`        VARCHAR(255) NOT NULL COMMENT '会议标题',
    `begin_time`   DATETIME     DEFAULT NULL COMMENT '开始时间',
    `end_time`     DATETIME     DEFAULT NULL COMMENT '结束时间',
    `location`     VARCHAR(64)  DEFAULT NULL COMMENT '地点ID（关联 meeting_geo 表）',
    `url`          VARCHAR(512) DEFAULT NULL COMMENT '会议封面/直播链接',
    `views`        BIGINT       DEFAULT 0 COMMENT '浏览量',
    `type`         BIGINT       DEFAULT NULL COMMENT '会议主题类型ID',
    `status`       TINYINT      DEFAULT 0 COMMENT '状态：0=未开始，1=进行中，2=已结束',
    `meeting_type` BIGINT       DEFAULT NULL COMMENT '开展类型（线上/线下/混合）',
    `del_flag`     CHAR(1)      DEFAULT '0' COMMENT '删除标记：0=正常，2=已删除',
    `create_by`    VARCHAR(64)  DEFAULT '' COMMENT '创建人',
    `create_time`  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`    VARCHAR(64)  DEFAULT '' COMMENT '更新人',
    `update_time`  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark`       VARCHAR(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_begin_time` (`begin_time`),
    KEY `idx_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会议主表';

-- ------------------------------------------------------------
-- 会议地理位置表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `meeting_geo` (
    `id`                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '地点ID',
    `country`           VARCHAR(64)  DEFAULT NULL COMMENT '国家',
    `formatted_address` VARCHAR(255) DEFAULT NULL COMMENT '格式化地址',
    `province`          VARCHAR(64)  DEFAULT NULL COMMENT '省份',
    `city`              VARCHAR(64)  DEFAULT NULL COMMENT '城市',
    `citycode`          VARCHAR(16)  DEFAULT NULL COMMENT '城市编码',
    `district`          VARCHAR(64)  DEFAULT NULL COMMENT '区县',
    `street`            VARCHAR(128) DEFAULT NULL COMMENT '街道',
    `number`            VARCHAR(64)  DEFAULT NULL COMMENT '门牌号',
    `adcode`            VARCHAR(16)  DEFAULT NULL COMMENT '区域编码',
    `location`          VARCHAR(64)  DEFAULT NULL COMMENT '坐标（经度,纬度）',
    `del_flag`          CHAR(1)      DEFAULT '0' COMMENT '删除标记',
    `create_by`         VARCHAR(64)  DEFAULT '' COMMENT '创建人',
    `create_time`       DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`         VARCHAR(64)  DEFAULT '' COMMENT '更新人',
    `update_time`       DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会议地理位置表';

-- ------------------------------------------------------------
-- 会议综合评分表（LLM × 0.4 + views × 0.6，Softmax 归一化）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `meeting_rate` (
    `id`         BIGINT         NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `meeting_id` BIGINT         NOT NULL COMMENT '会议ID',
    `rate`       DECIMAL(20,10) DEFAULT 0 COMMENT '综合评分（Softmax 归一化后）',
    PRIMARY KEY (`id`),
    KEY `idx_meeting_id` (`meeting_id`),
    KEY `idx_rate` (`rate`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会议综合评分表';

-- ------------------------------------------------------------
-- 系统用户表（认证服务使用）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_user` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username`    VARCHAR(64)  NOT NULL COMMENT '用户名',
    `password`    VARCHAR(128) NOT NULL COMMENT '密码（BCrypt 加密）',
    `nickname`    VARCHAR(64)  DEFAULT NULL COMMENT '昵称',
    `roles`       VARCHAR(255) DEFAULT 'ROLE_USER' COMMENT '角色（逗号分隔）',
    `status`      TINYINT      DEFAULT 1 COMMENT '状态：0=禁用，1=启用',
    `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- ------------------------------------------------------------
-- 初始数据：管理员账号（密码：123456，BCrypt 加密）
-- ------------------------------------------------------------
INSERT IGNORE INTO `sys_user` (`username`, `password`, `nickname`, `roles`, `status`)
VALUES ('admin', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '管理员', 'ROLE_ADMIN,ROLE_USER', 1);

INSERT IGNORE INTO `sys_user` (`username`, `password`, `nickname`, `roles`, `status`)
VALUES ('test', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '测试用户', 'ROLE_USER', 1);

-- ------------------------------------------------------------
-- 测试数据：会议地理位置
-- ------------------------------------------------------------
INSERT IGNORE INTO `meeting_geo` (`id`, `country`, `formatted_address`, `province`, `city`, `citycode`, `district`, `location`)
VALUES
(1, '中国', '北京市朝阳区望京SOHO', '北京市', '北京市', '010', '朝阳区', '116.491,39.996'),
(2, '中国', '上海市浦东新区陆家嘴金融中心', '上海市', '上海市', '021', '浦东新区', '121.499,31.239'),
(3, '中国', '广州市天河区珠江新城', '广东省', '广州市', '020', '天河区', '113.323,23.120');

-- ------------------------------------------------------------
-- 测试数据：会议
-- ------------------------------------------------------------
INSERT IGNORE INTO `meeting` (`id`, `title`, `begin_time`, `end_time`, `location`, `url`, `views`, `type`, `status`, `meeting_type`)
VALUES
(1, '人工智能发展峰会2025', '2025-04-01 09:00:00', '2025-04-01 18:00:00', '1', 'https://example.com/ai-summit', 1500, 1, 0, 1),
(2, '全球网络安全研讨会', '2025-04-15 10:00:00', '2025-04-15 17:00:00', '2', 'https://example.com/security-conf', 2300, 2, 0, 2),
(3, '大数据与云计算大会', '2025-05-01 09:00:00', '2025-05-02 18:00:00', '3', 'https://example.com/bigdata', 890, 3, 0, 1),
(4, '元宇宙技术论坛', '2025-05-20 14:00:00', '2025-05-20 20:00:00', '1', 'https://example.com/metaverse', 3100, 1, 0, 3);
