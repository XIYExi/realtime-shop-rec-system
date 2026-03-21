package com.rec.rec.controller;

import com.rec.common.core.R;
import com.rec.rec.domain.DTO.ProductDTO;
import com.rec.rec.feign.RemoteSparkService;
import com.rec.rec.kafka.UserBehaviorProducer;
import com.rec.rec.schedule.ProductRateScheduler;
import com.rec.rec.service.RecService;
import com.rec.common.dto.ComputeRequestDTO;
import com.rec.common.dto.ComputeResultDTO;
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
@Tag(name = "推荐算法接口", description = "内容推荐、热门推荐、实时流推荐")
@RestController
@RequestMapping("/rec")
@RequiredArgsConstructor
@Validated
public class RecController {

    private final RecService recService;
    private final UserBehaviorProducer userBehaviorProducer;
    private final RemoteSparkService remoteSparkService;
    private final ProductRateScheduler productRateScheduler;

    /**
     * 基于内容推荐
     * 用于商品详细页底部"相似商品推荐"模块
     * Spark 离线计算商品内容余弦相似度，结果存入 MongoDB content_product_rec
     *
     * @param productId 当前商品ID
     * @return 最多 4 条相似商品
     */
    @Operation(
            summary = "基于内容推荐",
            description = "根据商品ID，从 MongoDB 中取相似度 Top4 推荐，无数据时降级为热门推荐"
    )
    @GetMapping("/content")
    public R<List<ProductDTO>> contentRec(
            @Parameter(description = "当前商品ID", required = true)
            @RequestParam("productId") @NotNull Long productId) {
        List<ProductDTO> result = recService.selectContentRecProductList(productId);
        return R.ok(result);
    }

    /**
     * 热门商品冷启动推荐
     * 用于新用户无历史行为时的首页推荐
     * 基于销量、评分、评论数综合计算热度评分 Top4
     *
     * @return 最多 4 条热门商品
     */
    @Operation(
            summary = "热门商品推荐",
            description = "返回热门商品（基于销量、评分、评论数综合计算）Top4，适用于冷启动场景"
    )
    @GetMapping("/hot")
    public R<List<ProductDTO>> hotRec() {
        List<ProductDTO> result = recService.selectHotRecProductList();
        return R.ok(result);
    }

    /**
     * 实时流推荐
     * 用于首页个性化推荐
     * Spark Streaming 根据用户实时行为计算兴趣得分，结果存入 MongoDB "stream_rec"
     * 若用户无历史数据（冷启动），自动降级为热门推荐
     *
     * @param userId 用户ID
     * @param trackImpression 是否追踪曝光事件（默认false，避免首页瀑布流重复埋点）
     * @return 最多 4 条个性化推荐商品
     */
    @Operation(
            summary = "实时流推荐",
            description = "根据用户ID，从 MongoDB stream_rec 集合取 Top4 个性化推荐，无数据时降级为热门推荐"
    )
    @GetMapping("/stream")
    public R<List<ProductDTO>> streamRec(
            @Parameter(description = "用户ID", required = true)
            @RequestParam("userId") @NotNull Long userId) {
        List<ProductDTO> result = recService.selectStreamRecProductList(userId);
        return R.ok(result);
    }

    /**
     * 为 Agent 提供推荐列表
     *
     * @param userId 用户ID
     * @return 推荐商品列表
     */
    @Operation(
            summary = "为 Agent 提供推荐列表",
            description = "供 Agent 模块调用，根据 userId 返回推荐商品列表（直接透传实时流推荐结果）"
    )
    @GetMapping("/for-agent")
    public List<ProductDTO> recForAgent(
            @Parameter(description = "用户ID", required = true)
            @RequestParam("userId") @NotNull Long userId) {
        return recService.selectStreamRecProductList(userId);
    }

    /**
     * 触发Spark离线推荐计算（完整计算）
     * 调用rec-spark服务执行ALS和内容推荐计算
     */
    @Operation(
            summary = "触发完整推荐计算",
            description = "调用Spark服务执行ALS协同过滤和内容推荐计算，结果存入MongoDB"
    )
    @PostMapping("/compute/all")
    public R<ComputeResultDTO> triggerComputeAll(
            @Parameter(description = "计算参数，不传则使用默认配置")
            @RequestBody(required = false) ComputeRequestDTO request) {
        if (request == null) {
            request = new ComputeRequestDTO();
        }
        R<ComputeResultDTO> result = remoteSparkService.computeAll(request);
        return result;
    }

    /**
     * 触发Spark ALS推荐计算
     */
    @Operation(
            summary = "触发ALS推荐计算",
            description = "调用Spark服务执行ALS协同过滤计算"
    )
    @PostMapping("/compute/als")
    public R<ComputeResultDTO> triggerComputeALS(
            @Parameter(description = "计算参数，不传则使用默认配置")
            @RequestBody(required = false) ComputeRequestDTO request) {
        if (request == null) {
            request = new ComputeRequestDTO();
        }
        return remoteSparkService.computeALS(request);
    }

    /**
     * 触发Spark内容推荐计算
     */
    @Operation(
            summary = "触发内容推荐计算",
            description = "调用Spark服务执行基于内容的推荐计算"
    )
    @PostMapping("/compute/content")
    public R<ComputeResultDTO> triggerComputeContent(
            @Parameter(description = "计算参数，不传则使用默认配置")
            @RequestBody(required = false) ComputeRequestDTO request) {
        if (request == null) {
            request = new ComputeRequestDTO();
        }
        return remoteSparkService.computeContentBased(request);
    }

    /**
     * 获取好评商品推荐 (按rating排序)
     * 用于首页第二栏展示
     *
     * @param page 页码，从1开始
     * @param size 每页数量
     * @return 好评商品列表
     */
    @Operation(
            summary = "好评商品推荐",
            description = "返回按评分排序的好评商品，用于首页展示"
    )
    @GetMapping("/top-rated")
    public R<List<ProductDTO>> topRatedRec(
            @Parameter(description = "页码", example = "1")
            @RequestParam(defaultValue = "1") Integer page,
            @Parameter(description = "每页数量", example = "10")
            @RequestParam(defaultValue = "10") Integer size) {
        List<ProductDTO> result = recService.selectTopRatedProductList(page, size);
        return R.ok(result);
    }

    /**
     * 分页获取商品列表
     *
     * @param page 页码
     * @param size 每页数量
     * @param category 类别，可选
     * @param sort 排序方式，可选（hot按热度，new按最新，默认按id倒序）
     * @return 商品列表
     */
    @Operation(
            summary = "分页获取商品",
            description = "支持分页的商品列表查询，支持类别过滤和排序"
    )
    @GetMapping("/products")
    public R<List<ProductDTO>> getProducts(
            @Parameter(description = "页码", example = "1")
            @RequestParam(defaultValue = "1") Integer page,
            @Parameter(description = "每页数量", example = "20")
            @RequestParam(defaultValue = "20") Integer size,
            @Parameter(description = "类别，可选（all或空表示全部）")
            @RequestParam(required = false) String category,
            @Parameter(description = "排序方式，可选（hot按热度，new按最新）")
            @RequestParam(required = false) String sort) {
        List<ProductDTO> result = recService.selectProductList(page, size, category, sort);
        return R.ok(result);
    }

    /**
     * 获取所有商品分类
     *
     * @return 分类列表
     */
    @Operation(
            summary = "获取商品分类",
            description = "获取所有商品分类列表"
    )
    @GetMapping("/categories")
    public R<List<String>> getCategories() {
        List<String> result = recService.selectAllCategories();
        return R.ok(result);
    }

    /**
     * 获取单个商品详情
     *
     * @param id 商品ID
     * @return 商品详情
     */
    @Operation(
            summary = "获取商品详情",
            description = "根据商品ID获取详细信息"
    )
    @GetMapping("/product/{id}")
    public R<ProductDTO> getProductById(
            @Parameter(description = "商品ID", required = true)
            @PathVariable("id") @NotNull Long id) {
        ProductDTO result = recService.selectProductById(id);
        if (result == null) {
            return R.fail("商品不存在");
        }
        return R.ok(result);
    }

    /**
     * 获取更多热门商品（分页）
     * 用于热门商品详情页面
     *
     * @param page 页码
     * @param size 每页数量
     * @return 热门商品列表
     */
    @Operation(
            summary = "更多热门商品",
            description = "分页获取热门商品，按总评论数排序"
    )
    @GetMapping("/hot-more")
    public R<List<ProductDTO>> getMoreHotRec(
            @Parameter(description = "页码", example = "1")
            @RequestParam(defaultValue = "1") Integer page,
            @Parameter(description = "每页数量", example = "20")
            @RequestParam(defaultValue = "20") Integer size) {
        List<ProductDTO> result = recService.selectHotRecProductListWithPagination(page, size);
        return R.ok(result);
    }

    /**
     * 获取更多好评商品（分页）
     * 用于好评商品详情页面
     *
     * @param page 页码
     * @param size 每页数量
     * @return 好评商品列表
     */
    @Operation(
            summary = "更多好评商品",
            description = "分页获取好评商品，按评分排序"
    )
    @GetMapping("/top-rated-more")
    public R<List<ProductDTO>> getMoreTopRatedRec(
            @Parameter(description = "页码", example = "1")
            @RequestParam(defaultValue = "1") Integer page,
            @Parameter(description = "每页数量", example = "20")
            @RequestParam(defaultValue = "20") Integer size) {
        List<ProductDTO> result = recService.selectTopRatedProductList(page, size);
        return R.ok(result);
    }

    /**
     * 检查Spark服务健康状态
     */
    @Operation(
            summary = "Spark服务健康检查",
            description = "检查rec-spark微服务是否正常运行"
    )
    @GetMapping("/spark/health")
    public R<String> sparkHealth() {
        return remoteSparkService.health();
    }

    /**
     * 手动触发商品综合评分计算
     * 用于初始化或紧急刷新product_rate表数据
     */
    @Operation(
            summary = "手动触发商品评分计算",
            description = "立即执行商品综合评分计算，更新product_rate表。正常情况下由每天凌晨2点定时任务自动执行。"
    )
    @PostMapping("/sync-rate")
    public R<String> syncProductRates() {
        productRateScheduler.updateProductRates();
        return R.ok("商品评分计算已触发");
    }

    /**
     * 接收用户行为埋点
     */
    @Operation(
            summary = "用户行为埋点",
            description = "接收前端用户行为（如：click, favorite, cart），异步发送至Kafka用于实时训练"
    )
    @PostMapping("/track")
    public R<Void> trackBehavior(
            @Parameter(description = "用户ID", required = true) @RequestParam("userId") @NotNull Long userId,
            @Parameter(description = "商品ID", required = true) @RequestParam("productId") @NotNull Long productId,
            @Parameter(description = "行为类型(click/favorite/cart)", required = true) @RequestParam("eventType") @NotNull String eventType) {
        userBehaviorProducer.sendBehaviorEvent(userId, productId, eventType);
        return R.ok();
    }
}
