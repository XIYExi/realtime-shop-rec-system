package com.rec.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 推荐计算结果DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "推荐计算结果")
public class ComputeResultDTO implements Serializable {

    @Schema(description = "是否成功")
    private Boolean success;

    @Schema(description = "消息")
    private String message;

    @Schema(description = "用户推荐数量")
    private Long userRecCount;

    @Schema(description = "商品相似度数量")
    private Long productRecCount;

    @Schema(description = "内容推荐数量")
    private Long contentRecCount;

    @Schema(description = "耗时(毫秒)")
    private Long costTime;

    public static ComputeResultDTO success(String message, Long costTime) {
        return new ComputeResultDTO(true, message, null, null, null, costTime);
    }

    public static ComputeResultDTO success(String message, Long userRecCount, Long productRecCount, Long contentRecCount, Long costTime) {
        return new ComputeResultDTO(true, message, userRecCount, productRecCount, contentRecCount, costTime);
    }

    public static ComputeResultDTO fail(String message) {
        return new ComputeResultDTO(false, message, null, null, null, null);
    }
}
