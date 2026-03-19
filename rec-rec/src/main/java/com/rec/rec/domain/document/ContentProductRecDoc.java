package com.rec.rec.domain.document;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.util.List;

/**
 * 基于内容的商品推荐结果 MongoDB 文档
 * Spark 离线计算商品内容相似度后写入此集合
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "content_product_rec")
public class ContentProductRecDoc implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 被推荐的源商品ID */
    private Integer productId;

    /** 推荐列表（按相似度降序） */
    private List<RecommendationDoc> recs;
}
