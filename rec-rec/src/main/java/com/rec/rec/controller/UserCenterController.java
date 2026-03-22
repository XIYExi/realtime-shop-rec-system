package com.rec.rec.controller;

import com.rec.common.core.R;
import com.rec.rec.domain.DTO.BrowseHistoryDTO;
import com.rec.rec.domain.DTO.FavoriteDTO;
import com.rec.rec.domain.DTO.PageResultDTO;
import com.rec.rec.domain.DTO.PurchaseRecordDTO;
import com.rec.rec.service.UserCenterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "用户中心接口", description = "浏览记录、收藏、购买记录")
@RestController
@RequestMapping("/rec/user-center")
@RequiredArgsConstructor
public class UserCenterController {

    private final UserCenterService userCenterService;

    @Operation(summary = "获取浏览记录")
    @GetMapping("/history")
    public R<PageResultDTO<BrowseHistoryDTO>> getHistory(
            @RequestParam("userId") Long userId,
            @RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") long pageSize) {
        return R.ok(userCenterService.getBrowseHistory(userId, pageNum, pageSize));
    }

    @Operation(summary = "添加浏览记录")
    @PostMapping("/history/add")
    public R<Void> addHistory(
            @RequestParam("userId") Long userId,
            @RequestParam("productId") Long productId) {
        userCenterService.addBrowseHistory(userId, productId);
        return R.ok();
    }

    @Operation(summary = "获取收藏记录")
    @GetMapping("/favorites")
    public R<PageResultDTO<FavoriteDTO>> getFavorites(
            @RequestParam("userId") Long userId,
            @RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") long pageSize) {
        return R.ok(userCenterService.getFavorites(userId, pageNum, pageSize));
    }

    @Operation(summary = "添加收藏")
    @PostMapping("/favorites/add")
    public R<Void> addFavorite(
            @RequestParam("userId") Long userId,
            @RequestParam("productId") Long productId) {
        userCenterService.addFavorite(userId, productId);
        return R.ok();
    }

    @Operation(summary = "取消收藏")
    @PostMapping("/favorites/remove")
    public R<Void> removeFavorite(
            @RequestParam("userId") Long userId,
            @RequestParam("productId") Long productId) {
        userCenterService.removeFavorite(userId, productId);
        return R.ok();
    }

    @Operation(summary = "检查是否已收藏")
    @GetMapping("/favorites/check")
    public R<Boolean> checkFavorite(
            @RequestParam("userId") Long userId,
            @RequestParam("productId") Long productId) {
        return R.ok(userCenterService.isFavorite(userId, productId));
    }

    @Operation(summary = "获取购买记录")
    @GetMapping("/purchases")
    public R<PageResultDTO<PurchaseRecordDTO>> getPurchases(
            @RequestParam("userId") Long userId,
            @RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") long pageSize) {
        return R.ok(userCenterService.getPurchaseRecords(userId, pageNum, pageSize));
    }
}
