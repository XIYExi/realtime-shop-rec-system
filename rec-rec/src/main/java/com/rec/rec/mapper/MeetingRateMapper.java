package com.rec.rec.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rec.rec.domain.DO.MeetingRateDO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;

/**
 * 会议评分 Mapper
 */
@Mapper
public interface MeetingRateMapper extends BaseMapper<MeetingRateDO> {

    /**
     * 清空会议评分表（每次定时任务重新计算前执行）
     */
    @Delete("DELETE FROM meeting_rate")
    void clearMeetingRate();
}
