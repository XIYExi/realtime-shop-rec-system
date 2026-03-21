package com.rec.spark.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 推荐算法参数配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "rec.spark")
public class SparkProperties {

    /** ALS算法参数 */
    private Als als = new Als();

    /** 推荐数量配置 */
    private Rec rec = new Rec();

    @Data
    public static class Als {
        /** 隐特征维度 */
        private int rank = 50;
        /** 迭代次数 */
        private int iterations = 10;
        /** 正则化系数 */
        private double lambda = 0.01;
    }

    @Data
    public static class Rec {
        /** 用户最大推荐数 */
        private int userMaxRecommendations = 1000;
        /** 商品最大推荐数 */
        private int productMaxRecommendations = 1000;
        /** 相似度阈值 */
        private double similarityThreshold = 0.4;
        /** 内容推荐特征数 */
        private int numFeatures = 800;
    }
}
