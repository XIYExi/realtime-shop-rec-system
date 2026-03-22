package com.rec.rec.service;

import com.rec.rec.domain.DTO.BrowseHistoryDTO;
import com.rec.rec.domain.DTO.FavoriteDTO;
import com.rec.rec.domain.DTO.PageResultDTO;
import com.rec.rec.domain.DTO.PurchaseRecordDTO;

public interface UserCenterService {

    /**
     * 获取浏览记录（分页）
     */
    PageResultDTO<BrowseHistoryDTO> getBrowseHistory(Long userId, long pageNum, long pageSize);

    /**
     * 添加浏览记录
     */
    void addBrowseHistory(Long userId, Long productId);

    /**
     * 获取收藏记录（分页）
     */
    PageResultDTO<FavoriteDTO> getFavorites(Long userId, long pageNum, long pageSize);

    /**
     * 添加收藏
     */
    void addFavorite(Long userId, Long productId);

    /**
     * 取消收藏
     */
    void removeFavorite(Long userId, Long productId);

    /**
     * 检查是否已收藏
     */
    boolean isFavorite(Long userId, Long productId);

    /**
     * 获取购买记录（分页）
     */
    PageResultDTO<PurchaseRecordDTO> getPurchaseRecords(Long userId, long pageNum, long pageSize);
}
