package com.rec.rec.service;

import com.rec.rec.domain.DTO.ProductDTO;

import java.util.List;

/**
 * 推荐算法 Service
 */
public interface RecService {

    /**
     * 基于内容推荐
     * 从 MongoDB content_product_rec 集合中，根据 productId 找到最相似的 4 条推荐
     *
     * @param productId 源商品ID（用户当前浏览的商品）
     * @return 推荐商品列表（最多 4 条）
     */
    List<ProductDTO> selectContentRecProductList(Long productId);

    /**
     * 热门商品冷启动推荐
     * 从 MySQL product_rate 表中取综合评分 Top4 的商品
     * 适用于：新用户无历史行为、实时推荐为空时的降级方案
     *
     * @return 推荐商品列表（最多 4 条）
     */
    List<ProductDTO> selectHotRecProductList();

    /**
     * 实时流推荐
     * 从 MongoDB stream_rec 集合中，根据 userId 取实时推荐 Top4
     * 若无数据（新用户/冷启动），降级为热门商品推荐
     *
     * @param userId 用户ID
     * @return 推荐商品列表（最多 4 条）
     */
    List<ProductDTO> selectStreamRecProductList(Long userId);

    /**
     * 获取好评商品列表（按评分排序）
     *
     * @param page 页码
     * @param size 每页数量
     * @return 好评商品列表
     */
    List<ProductDTO> selectTopRatedProductList(Integer page, Integer size);

    /**
     * 分页获取商品列表
     *
     * @param page 页码
     * @param size 每页数量
     * @param category 类别，如果为空则查询所有
     * @param sort 排序方式，例如 "hot"（按热度倒序）、"new"（按最新时间倒序）、默认按id倒序
     * @return 商品列表
     */
    List<ProductDTO> selectProductList(Integer page, Integer size, String category, String sort);


    /**
     * 获取所有商品分类
     * @return 分类列表
     */
    List<String> selectAllCategories();

    /**
     * 根据ID获取商品详情
     *
     * @param id 商品ID
     * @return 商品详情
     */
    ProductDTO selectProductById(Long id);

    /**
     * 分页获取热门商品列表
     *
     * @param page 页码
     * @param size 每页数量
     * @return 热门商品列表
     */
    List<ProductDTO> selectHotRecProductListWithPagination(Integer page, Integer size);
    
    /**
     * 刷新本地缓存
     * 从Redis重新加载热门和好评商品缓存到本地内存
     */
    void refreshLocalCache();
}
