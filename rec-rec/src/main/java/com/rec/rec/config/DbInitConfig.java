package com.rec.rec.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import jakarta.annotation.PostConstruct;

@Configuration
@RequiredArgsConstructor
public class DbInitConfig {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void init() {
        String createCartTable = "CREATE TABLE IF NOT EXISTS `cart` (" +
                "  `id` bigint(20) NOT NULL AUTO_INCREMENT," +
                "  `user_id` bigint(20) NOT NULL," +
                "  `product_id` bigint(20) NOT NULL," +
                "  `quantity` int(11) NOT NULL DEFAULT 1," +
                "  `create_time` datetime DEFAULT CURRENT_TIMESTAMP," +
                "  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "  PRIMARY KEY (`id`)," +
                "  UNIQUE KEY `uk_user_product` (`user_id`, `product_id`)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车表';";

        String createPurchaseRecordTable = "CREATE TABLE IF NOT EXISTS `purchase_record` (" +
                "  `id` bigint(20) NOT NULL AUTO_INCREMENT," +
                "  `user_id` bigint(20) NOT NULL," +
                "  `product_id` bigint(20) NOT NULL," +
                "  `quantity` int(11) NOT NULL," +
                "  `price` decimal(10,2) NOT NULL," +
                "  `create_time` datetime DEFAULT CURRENT_TIMESTAMP," +
                "  PRIMARY KEY (`id`)," +
                "  KEY `idx_user_id` (`user_id`)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购买记录表';";

        jdbcTemplate.execute(createCartTable);
        jdbcTemplate.execute(createPurchaseRecordTable);
    }
}
