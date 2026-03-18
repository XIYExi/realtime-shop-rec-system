package com.rec.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rec.auth.domain.SysUserDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统用户 Mapper
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUserDO> {
}
