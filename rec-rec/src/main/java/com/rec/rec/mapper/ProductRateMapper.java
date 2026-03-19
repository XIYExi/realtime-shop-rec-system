package com.rec.rec.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rec.rec.domain.DO.ProductRateDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 商品综合评分 Mapper
 */
@Mapper
public interface ProductRateMapper extends BaseMapper<ProductRateDO> {
}
