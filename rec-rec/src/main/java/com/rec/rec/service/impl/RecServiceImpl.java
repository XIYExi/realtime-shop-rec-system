package com.rec.rec.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.rec.common.exception.ServiceException;
import com.rec.rec.domain.DO.MeetingDO;
import com.rec.rec.domain.DO.MeetingGeoDO;
import com.rec.rec.domain.DO.MeetingRateDO;
import com.rec.rec.domain.DTO.MeetingDTO;
import com.rec.rec.domain.DTO.MeetingGeoDTO;
import com.rec.rec.domain.document.ContentMeetingRecDoc;
import com.rec.rec.domain.document.RecommendationDoc;
import com.rec.rec.domain.document.StreamMeetingRecDoc;
import com.rec.rec.mapper.MeetingGeoMapper;
import com.rec.rec.mapper.MeetingMapper;
import com.rec.rec.mapper.MeetingRateMapper;
import com.rec.rec.service.RecService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.MatchOperation;
import org.springframework.data.mongodb.core.aggregation.ProjectionOperation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 推荐算法 Service 实现
 *
 * <p>三种推荐策略：</p>
 * <ol>
 *   <li>基于内容推荐：Spark 离线计算会议间余弦相似度，结果存 MongoDB content_meeting_rec</li>
 *   <li>LLM统计推荐（冷启动）：LLM打分 × 0.4 + views归一化 × 0.6，Softmax 后存 MySQL meeting_rate</li>
 *   <li>实时流推荐：Spark Streaming 根据用户行为实时计算，结果存 MongoDB "stream rec"</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecServiceImpl implements RecService {

    private final MongoTemplate mongoTemplate;
    private final MeetingMapper meetingMapper;
    private final MeetingGeoMapper meetingGeoMapper;
    private final MeetingRateMapper meetingRateMapper;

    /** 每次推荐返回的最大条数 */
    private static final int REC_LIMIT = 4;

    /**
     * 基于内容推荐
     * 在会议详细页底部，根据当前会议与其他会议的内容相似度进行推荐
     */
    @Override
    public List<MeetingDTO> selectContentRecMeetingList(Long meetingId) {
        // 1. 从 MongoDB 聚合查询，取 meetingId 对应的 Top N 推荐
        MatchOperation matchOp = Aggregation.match(Criteria.where("meetingId").is(meetingId.intValue()));
        ProjectionOperation projOp = Aggregation.project()
                .and("meetingId").as("meetingId")
                .and("recs").slice(REC_LIMIT).as("recs");
        Aggregation aggregation = Aggregation.newAggregation(matchOp, projOp);

        List<ContentMeetingRecDoc> results = mongoTemplate
                .aggregate(aggregation, ContentMeetingRecDoc.class, ContentMeetingRecDoc.class)
                .getMappedResults();

        // 2. 若 MongoDB 中无记录，降级为 LLM 统计推荐
        if (results.isEmpty() || results.get(0).getRecs() == null) {
            log.warn("content_meeting_rec 中未找到 meetingId={} 的推荐，降级为 LLM 统计推荐", meetingId);
            return this.selectStaticLLMRecMeetingList();
        }

        // 3. 根据推荐 meetingId 从 MySQL 查会议详情并封装
        return results.get(0).getRecs().stream()
                .map(rec -> assembleMeetingDTO(rec.getMeetingId().longValue()))
                .collect(Collectors.toList());
    }

    /**
     * LLM 统计冷启动推荐
     * 按综合评分降序取 Top4（rate = Softmax(0.6*views_norm + 0.4*llm_score_norm)）
     */
    @Override
    public List<MeetingDTO> selectStaticLLMRecMeetingList() {
        QueryWrapper<MeetingRateDO> wrapper = new QueryWrapper<>();
        wrapper.last("ORDER BY rate DESC LIMIT " + REC_LIMIT);
        List<MeetingRateDO> meetingRates = meetingRateMapper.selectList(wrapper);

        return meetingRates.stream()
                .map(rate -> assembleMeetingDTO(rate.getMeetingId()))
                .collect(Collectors.toList());
    }

    /**
     * 实时流推荐（首页）
     * 根据用户历史行为的实时兴趣得分，从 MongoDB "stream rec" 集合取 Top4
     * 无数据时降级为 LLM 统计推荐
     */
    @Override
    public List<MeetingDTO> selectStreamRecMeetingList(Long userId) {
        // 1. 从 MongoDB 聚合查询用户实时推荐
        MatchOperation matchOp = Aggregation.match(Criteria.where("userId").is(userId.intValue()));
        ProjectionOperation projOp = Aggregation.project()
                .and("userId").as("userId")
                .and("recs").slice(REC_LIMIT).as("recs");
        Aggregation aggregation = Aggregation.newAggregation(matchOp, projOp);

        List<StreamMeetingRecDoc> results = mongoTemplate
                .aggregate(aggregation, StreamMeetingRecDoc.class, StreamMeetingRecDoc.class)
                .getMappedResults();

        // 2. 无实时推荐数据（冷启动），降级为 LLM 统计推荐
        if (results.isEmpty() || results.get(0).getRecs() == null || results.get(0).getRecs().isEmpty()) {
            log.info("userId={} 无实时推荐数据，降级为 LLM 统计推荐", userId);
            return this.selectStaticLLMRecMeetingList();
        }

        // 3. 封装推荐结果
        List<RecommendationDoc> recs = results.get(0).getRecs();
        return recs.stream()
                .map(rec -> assembleMeetingDTO(rec.getMeetingId().longValue()))
                .collect(Collectors.toList());
    }

    /**
     * 根据 meetingId 组装 MeetingDTO（含地理位置信息）
     *
     * @param meetingId 会议ID
     * @return MeetingDTO
     */
    private MeetingDTO assembleMeetingDTO(Long meetingId) {
        MeetingDO meeting = meetingMapper.selectById(meetingId);
        if (meeting == null) {
            log.warn("会议 meetingId={} 不存在，跳过", meetingId);
            return null;
        }

        MeetingDTO dto = new MeetingDTO();
        BeanUtils.copyProperties(meeting, dto);

        // 查询地理位置
        try {
            Long locationId = Long.parseLong(meeting.getLocation());
            MeetingGeoDO geo = meetingGeoMapper.selectById(locationId);
            if (geo != null) {
                MeetingGeoDTO geoDTO = new MeetingGeoDTO();
                BeanUtils.copyProperties(geo, geoDTO);
                dto.setLocation(geoDTO);
            }
        } catch (NumberFormatException e) {
            log.warn("会议 meetingId={} location 字段非数字: {}", meetingId, meeting.getLocation());
        }

        return dto;
    }
}
