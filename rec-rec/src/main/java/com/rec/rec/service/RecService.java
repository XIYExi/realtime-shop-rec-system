package com.rec.rec.service;

import com.rec.rec.domain.DTO.MeetingDTO;

import java.util.List;

/**
 * 推荐算法 Service
 */
public interface RecService {

    /**
     * 基于内容推荐
     * 从 MongoDB content_meeting_rec 集合中，根据 meetingId 找到最相似的 4 条推荐
     *
     * @param meetingId 源会议ID（用户当前浏览的会议）
     * @return 推荐会议列表（最多 4 条）
     */
    List<MeetingDTO> selectContentRecMeetingList(Long meetingId);

    /**
     * LLM 统计冷启动推荐
     * 从 MySQL meeting_rate 表中取综合评分 Top4 的会议
     * 适用于：新用户无历史行为、实时推荐为空时的降级方案
     *
     * @return 推荐会议列表（最多 4 条）
     */
    List<MeetingDTO> selectStaticLLMRecMeetingList();

    /**
     * 实时流推荐
     * 从 MongoDB stream_rec 集合中，根据 userId 取实时推荐 Top4
     * 若无数据（新用户/冷启动），降级为 LLM 统计推荐
     *
     * @param userId 用户ID
     * @return 推荐会议列表（最多 4 条）
     */
    List<MeetingDTO> selectStreamRecMeetingList(Long userId);
}
