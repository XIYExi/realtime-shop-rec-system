package com.rec.rec.controller;

import com.rec.common.core.R;
import com.rec.rec.domain.DTO.ProductDTO;
import com.rec.rec.kafka.UserBehaviorProducer;
import com.rec.rec.service.RecService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 推荐算法 Controller
 */
@Tag(name = "推荐算法接口", description = "基于内容的离线推荐、实时流推荐")
@RestController
@RequestMapping("/rec")
@RequiredArgsConstructor
@Validated
public class RecController {

    private final RecService recService;
    private final UserBehaviorProducer userBehaviorProducer;

    /**
     * 基于内容的离线推荐
     * 用于商品详细页底部"相似商品推荐"模块
     * Spark 离线计算商品 TF-IDF 内容余弦相似度，结果存入 MongoDB content_product_rec
     *
     * @param productId 当前商品ID
     * @return 最多 4 条相似商品
     */
    @Operation(
            summary = "基于内容的离线推荐",
            description = "根据商品ID，从 MongoDB 中取内容相似度 Top4 推荐，无数据时降级为热门商品推荐"
    )
    @GetMapping("/content")
    public R<List<ProductDTO>> contentRec(
            @Parameter(description = "当前商品ID", required = true)
            @RequestParam @NotNull Long productId) {
        List<ProductDTO> result = recService.selectContentRecProductList(productId);
        // 发送曝光事件到 Kafka
        result.stream()
                .filter(p -> p != null && p.getId() != null)
                .forEach(p -> userBehaviorProducer.sendBehaviorEvent(-1L, p.getId(), "impression"));
        return R.ok(result);
    }

    /**
     * 实时流推荐
     * 用于首页个性化推荐
     * Spark Streaming 根据用户实时行为计算兴趣得分，结果存入 MongoDB stream_rec
     * 若用户无历史数据（冷启动），自动降级为热门商品推荐
     *
     * @param userId 用户ID
     * @return 最多 4 条个性化推荐商品
     */
    @Operation(
            summary = "实时流推荐",
            description = "根据用户ID，从 MongoDB stream_rec 集合取 Top4 个性化推荐，无数据时降级为热门商品推荐"
    )
    @GetMapping("/stream")
    public R<List<ProductDTO>> streamRec(
            @Parameter(description = "用户ID", required = true)
            @RequestParam @NotNull Long userId) {
        List<ProductDTO> result = recService.selectStreamRecProductList(userId);
        // 发送曝光事件到 Kafka
        result.stream()
                .filter(p -> p != null && p.getId() != null)
                .forEach(p -> userBehaviorProducer.sendBehaviorEvent(userId, p.getId(), "impression"));
        return R.ok(result);
    }

    /**
     * 热门商品推荐（冷启动）
     * 用于新用户无历史行为时的首页推荐
     * 基于商品综合评分（销量 + 评分 + 评论数）降序返回 Top4
     *
     * @return 最多 4 条热门商品
     */
    @Operation(
            summary = "热门商品推荐",
            description = "返回综合热度 Top4 商品（基于销量、评分、评论数），适用于冷启动场景"
    )
    @GetMapping("/hot")
    public R<List<ProductDTO>> hotRec() {
        List<ProductDTO> result = recService.selectHotProductList();
        return R.ok(result);
    }

    /**
     * 为前端 Agent 提供推荐商品列表
     *
     * @param userId 用户ID（用于实时推荐）
     * @return 推荐商品列表（直接透传实时流推荐结果）
     */
    @Operation(
            summary = "为 Agent 提供推荐列表",
            description = "供 Agent 模块调用，根据 userId 返回推荐商品列表（直接透传实时流推荐结果）"
    )
    @GetMapping("/for-agent")
    public List<ProductDTO> recForAgent(
            @Parameter(description = "用户ID", required = true)
            @RequestParam @NotNull Long userId) {
        return recService.selectStreamRecProductList(userId);
    }
}
