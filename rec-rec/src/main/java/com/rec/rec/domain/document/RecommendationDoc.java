package com.rec.rec.domain.document;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 推荐结果条目（嵌入在 ContentProductRecDoc / StreamProductRecDoc 中）
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "推荐结果条目")
public class RecommendationDoc implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "推荐的商品ID")
    private Integer productId;

    @Schema(description = "相似度得分（越高越相似）")
    private Double score;
}
