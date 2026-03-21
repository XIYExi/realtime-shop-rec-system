package com.rec.spark.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Spark配置类
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "spark")
public class SparkConfig {

    /** Spark运行模式 */
    private String cores = "local[*]";

    /** 应用名称 */
    private String appName = "RecSparkService";

    /** MongoDB配置 */
    private Mongo mongo = new Mongo();

    /** MySQL配置 */
    private Mysql mysql = new Mysql();
    
    /** Hadoop配置 */
    private Hadoop hadoop = new Hadoop();

    @Data
    public static class Mongo {
        private String uri = "mongodb://localhost:27017/rec_db";
        private String db = "rec_db";
    }

    @Data
    public static class Mysql {
        private String url = "jdbc:mysql://localhost:3306/rec_db";
        private String user = "root";
        private String password = "";
        private String driver = "com.mysql.cj.jdbc.Driver";
    }

    @Data
    public static class Hadoop {
        private String defaultFs = "hdfs://192.168.31.94:9000";
        private boolean windowsInitHome = false;
    }
}
