package com.rec.rec.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rec.rec.domain.DO.MeetingGeoDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 会议地理位置 Mapper
 */
@Mapper
public interface MeetingGeoMapper extends BaseMapper<MeetingGeoDO> {
}
