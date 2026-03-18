package com.rec.rec.domain.document;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.util.List;

/**
 * 基于内容的推荐结果 MongoDB 文档
 * Spark 离线计算会议内容相似度后写入此集合
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "content_meeting_rec")
public class ContentMeetingRecDoc implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 被推荐的源会议ID */
    private Integer meetingId;

    /** 推荐列表（按相似度降序） */
    private List<RecommendationDoc> recs;
}
