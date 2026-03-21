package com.rec.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 推荐结果DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "推荐结果")
public class RecommendationDTO implements Serializable {

    @Schema(description = "用户ID或商品ID")
    private Long id;

    @Schema(description = "推荐列表")
    private List<RecItemDTO> recs;

    /**
     * 推荐项DTO
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "推荐项")
    public static class RecItemDTO implements Serializable {

        @Schema(description = "商品ID")
        private Long productId;

        @Schema(description = "推荐得分")
        private Double score;
    }
}
