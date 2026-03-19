package com.rec.rec.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rec.rec.domain.DO.ProductDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 商品 Mapper
 */
@Mapper
public interface ProductMapper extends BaseMapper<ProductDO> {

    /**
     * 根据类别查询商品
     */
    @Select("SELECT * FROM amazon_product WHERE product_category = #{category} AND status = 1 AND del_flag = '0' LIMIT #{limit}")
    List<ProductDO> selectByCategory(String category, Integer limit);

    /**
     * 查询畅销商品
     */
    @Select("SELECT * FROM amazon_product WHERE is_best_seller = 1 AND status = 1 AND del_flag = '0' LIMIT #{limit}")
    List<ProductDO> selectBestSellers(Integer limit);

    /**
     * 查询热门商品（按浏览量排序）
     */
    @Select("SELECT * FROM amazon_product WHERE status = 1 AND del_flag = '0' ORDER BY views DESC LIMIT #{limit}")
    List<ProductDO> selectHotProducts(Integer limit);
}
