package com.rec.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 推荐计算请求DTO
 */
@Data
@Schema(description = "推荐计算请求")
public class ComputeRequestDTO implements Serializable {

    @Schema(description = "Spark运行模式", example = "local[*]")
    private String sparkCores = "local[*]";

    @Schema(description = "MongoDB URI", example = "mongodb://localhost:27017/rec_db")
    private String mongoUri;

    @Schema(description = "MongoDB数据库名", example = "rec_db")
    private String mongoDb;

    @Schema(description = "MySQL URL", example = "jdbc:mysql://localhost:3306/rec_db")
    private String mysqlUrl;

    @Schema(description = "MySQL用户名", example = "root")
    private String mysqlUser;

    @Schema(description = "MySQL密码")
    private String mysqlPassword;
}
