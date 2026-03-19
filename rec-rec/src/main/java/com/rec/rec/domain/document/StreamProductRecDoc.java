package com.rec.rec.domain.document;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.util.List;

/**
 * 实时流商品推荐结果 MongoDB 文档
 * Spark Streaming 根据用户行为实时计算，写入此集合
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "stream_rec")
public class StreamProductRecDoc implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户ID */
    private Integer userId;

    /** 推荐列表（按实时兴趣得分降序） */
    private List<RecommendationDoc> recs;
}
