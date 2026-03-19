package com.rec.rec.service;

import com.rec.rec.domain.DTO.ProductDTO;

import java.util.List;

/**
 * 推荐算法 Service
 */
public interface RecService {

    /**
     * 基于内容的离线推荐
     * 从 MongoDB content_product_rec 集合中，根据 productId 找到最相似的推荐商品
     *
     * @param productId 源商品ID（用户当前浏览的商品）
     * @return 推荐商品列表（最多 REC_LIMIT 条）
     */
    List<ProductDTO> selectContentRecProductList(Long productId);

    /**
     * 实时流推荐
     * 从 MongoDB stream_rec 集合中，根据 userId 取实时推荐 Top4
     * 若无数据（新用户/冷启动），降级为综合评分推荐
     *
     * @param userId 用户ID
     * @return 推荐商品列表（最多 REC_LIMIT 条）
     */
    List<ProductDTO> selectStreamRecProductList(Long userId);

    /**
     * 冷启动推荐
     * 从 MySQL product_rate 表取综合评分 Top4 的商品
     * 适用于：新用户无历史行为、实时推荐为空时的降级方案
     *
     * @return 推荐商品列表（最多 REC_LIMIT 条）
     */
    List<ProductDTO> selectHotProductList();
}
