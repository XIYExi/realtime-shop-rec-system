package com.rec.rec.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rec.rec.domain.DO.BrowseHistoryDO;
import com.rec.rec.domain.DO.FavoriteDO;
import com.rec.rec.domain.DO.PurchaseRecordDO;
import com.rec.rec.domain.DTO.BrowseHistoryDTO;
import com.rec.rec.domain.DTO.FavoriteDTO;
import com.rec.rec.domain.DTO.PageResultDTO;
import com.rec.rec.domain.DTO.ProductDTO;
import com.rec.rec.domain.DTO.PurchaseRecordDTO;
import com.rec.rec.mapper.BrowseHistoryMapper;
import com.rec.rec.mapper.FavoriteMapper;
import com.rec.rec.mapper.PurchaseRecordMapper;
import com.rec.rec.service.RecService;
import com.rec.rec.service.UserCenterService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserCenterServiceImpl implements UserCenterService {

    private final BrowseHistoryMapper browseHistoryMapper;
    private final FavoriteMapper favoriteMapper;
    private final PurchaseRecordMapper purchaseRecordMapper;
    private final RecService recService;

    @Override
    public PageResultDTO<BrowseHistoryDTO> getBrowseHistory(Long userId, long pageNum, long pageSize) {
        Page<BrowseHistoryDO> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<BrowseHistoryDO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BrowseHistoryDO::getUserId, userId).orderByDesc(BrowseHistoryDO::getUpdateTime);
        browseHistoryMapper.selectPage(page, queryWrapper);

        List<BrowseHistoryDTO> dtoList = new ArrayList<>();
        for (BrowseHistoryDO historyDO : page.getRecords()) {
            BrowseHistoryDTO dto = new BrowseHistoryDTO();
            BeanUtils.copyProperties(historyDO, dto);
            ProductDTO productDTO = recService.selectProductById(historyDO.getProductId());
            dto.setProduct(productDTO);
            dtoList.add(dto);
        }

        return PageResultDTO.of(dtoList, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public void addBrowseHistory(Long userId, Long productId) {
        LambdaQueryWrapper<BrowseHistoryDO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BrowseHistoryDO::getUserId, userId).eq(BrowseHistoryDO::getProductId, productId);
        BrowseHistoryDO exist = browseHistoryMapper.selectOne(queryWrapper);
        if (exist != null) {
            exist.setUpdateTime(LocalDateTime.now());
            browseHistoryMapper.updateById(exist);
        } else {
            BrowseHistoryDO newRecord = new BrowseHistoryDO();
            newRecord.setUserId(userId);
            newRecord.setProductId(productId);
            browseHistoryMapper.insert(newRecord);
        }
    }

    @Override
    public PageResultDTO<FavoriteDTO> getFavorites(Long userId, long pageNum, long pageSize) {
        Page<FavoriteDO> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<FavoriteDO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FavoriteDO::getUserId, userId).orderByDesc(FavoriteDO::getCreateTime);
        favoriteMapper.selectPage(page, queryWrapper);

        List<FavoriteDTO> dtoList = new ArrayList<>();
        for (FavoriteDO favoriteDO : page.getRecords()) {
            FavoriteDTO dto = new FavoriteDTO();
            BeanUtils.copyProperties(favoriteDO, dto);
            ProductDTO productDTO = recService.selectProductById(favoriteDO.getProductId());
            dto.setProduct(productDTO);
            dtoList.add(dto);
        }

        return PageResultDTO.of(dtoList, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public void addFavorite(Long userId, Long productId) {
        LambdaQueryWrapper<FavoriteDO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FavoriteDO::getUserId, userId).eq(FavoriteDO::getProductId, productId);
        if (favoriteMapper.selectCount(queryWrapper) == 0) {
            FavoriteDO newFavorite = new FavoriteDO();
            newFavorite.setUserId(userId);
            newFavorite.setProductId(productId);
            favoriteMapper.insert(newFavorite);
        }
    }

    @Override
    public void removeFavorite(Long userId, Long productId) {
        LambdaQueryWrapper<FavoriteDO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FavoriteDO::getUserId, userId).eq(FavoriteDO::getProductId, productId);
        favoriteMapper.delete(queryWrapper);
    }

    @Override
    public boolean isFavorite(Long userId, Long productId) {
        LambdaQueryWrapper<FavoriteDO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FavoriteDO::getUserId, userId).eq(FavoriteDO::getProductId, productId);
        return favoriteMapper.selectCount(queryWrapper) > 0;
    }

    @Override
    public PageResultDTO<PurchaseRecordDTO> getPurchaseRecords(Long userId, long pageNum, long pageSize) {
        Page<PurchaseRecordDO> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<PurchaseRecordDO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(PurchaseRecordDO::getUserId, userId).orderByDesc(PurchaseRecordDO::getCreateTime);
        purchaseRecordMapper.selectPage(page, queryWrapper);

        List<PurchaseRecordDTO> dtoList = new ArrayList<>();
        for (PurchaseRecordDO recordDO : page.getRecords()) {
            PurchaseRecordDTO dto = new PurchaseRecordDTO();
            BeanUtils.copyProperties(recordDO, dto);
            ProductDTO productDTO = recService.selectProductById(recordDO.getProductId());
            dto.setProduct(productDTO);
            dtoList.add(dto);
        }

        return PageResultDTO.of(dtoList, page.getTotal(), page.getCurrent(), page.getSize());
    }
}
