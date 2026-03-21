package com.rec.rec.config;

import com.alibaba.fastjson2.JSON;
import com.rec.rec.domain.DTO.ProductDTO;
import com.rec.rec.feign.RemoteSparkService;
import com.rec.rec.service.RecService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * 推荐数据初始化器
 * 服务启动时预加载热门、好评商品到Redis缓存，并触发离线推荐计算
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecDataInitializer {

    private final RecService recService;
    private final RemoteSparkService remoteSparkService;
    private final StringRedisTemplate redisTemplate;

    // Redis缓存Key
    public static final String CACHE_HOT_TOP1000 = "rec:hot:top1000";
    public static final String CACHE_RATING_TOP1000 = "rec:rating:top1000";
    
    // 缓存过期时间（小时）
    private static final long CACHE_EXPIRE_HOURS = 24;

    /**
     * 服务启动时初始化推荐数据
     */
    @PostConstruct
    public void init() {
        log.info("=".repeat(60));
        log.info("开始初始化推荐数据...");
        log.info("=".repeat(60));
        
        long startTime = System.currentTimeMillis();
        
        // 异步并行执行缓存初始化任务
        CompletableFuture<Void> hotCacheFuture = CompletableFuture.runAsync(this::initHotProductsCache);
        CompletableFuture<Void> ratingCacheFuture = CompletableFuture.runAsync(this::initTopRatedCache);
        
        // 独立触发Spark计算，不等待其完成
        // CompletableFuture.runAsync(this::triggerOfflineCompute);
        
        // 仅等待缓存任务完成
        CompletableFuture.allOf(hotCacheFuture, ratingCacheFuture)
                .whenComplete((result, ex) -> {
                    long costTime = System.currentTimeMillis() - startTime;
                    if (ex != null) {
                        log.error("推荐数据初始化失败: {}", ex.getMessage(), ex);
                    } else {
                        log.info("=".repeat(60));
                        log.info("推荐数据初始化完成，总耗时: {}ms", costTime);
                        log.info("=".repeat(60));
                    }
                });
    }

    /**
     * 初始化热门商品缓存（前1000）
     */
    private void initHotProductsCache() {
        try {
            log.info("[1/3] 加载热门商品Top1000到Redis缓存...");
            long start = System.currentTimeMillis();
            
            // 查询更多数据以便去重后能达到1000条
            List<ProductDTO> hotProducts = recService.selectHotRecProductListWithPagination(1, 2000);
            
            // 按 productId 去重
            hotProducts = hotProducts.stream()
                    .filter(new java.util.function.Predicate<ProductDTO>() {
                        java.util.Set<String> seen = new java.util.HashSet<>();
                        @Override
                        public boolean test(ProductDTO p) {
                            return seen.add(p.getProductId());
                        }
                    })
                    .limit(1000)
                    .collect(java.util.stream.Collectors.toList());
            
            if (!hotProducts.isEmpty()) {
                String json = JSON.toJSONString(hotProducts);
                // 写入前先删除，确保完全覆盖
                redisTemplate.delete(CACHE_HOT_TOP1000);
                redisTemplate.opsForValue().set(CACHE_HOT_TOP1000, json, CACHE_EXPIRE_HOURS, TimeUnit.HOURS);
                log.info("  热门商品缓存完成: {} 条，耗时: {}ms", hotProducts.size(), System.currentTimeMillis() - start);
            } else {
                log.warn("  热门商品数据为空，跳过缓存");
            }
        } catch (Exception e) {
            log.error("  热门商品缓存失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 初始化好评商品缓存（前1000）
     */
    private void initTopRatedCache() {
        try {
            log.info("[2/3] 加载好评商品Top1000到Redis缓存...");
            long start = System.currentTimeMillis();
            
            // 查询更多数据以便去重后能达到1000条
            List<ProductDTO> topRatedProducts = recService.selectTopRatedProductList(1, 2000);
            
            // 按 productId 去重
            topRatedProducts = topRatedProducts.stream()
                    .filter(new java.util.function.Predicate<ProductDTO>() {
                        java.util.Set<String> seen = new java.util.HashSet<>();
                        @Override
                        public boolean test(ProductDTO p) {
                            return seen.add(p.getProductId());
                        }
                    })
                    .limit(1000)
                    .collect(java.util.stream.Collectors.toList());
            
            if (!topRatedProducts.isEmpty()) {
                String json = JSON.toJSONString(topRatedProducts);
                // 写入前先删除，确保完全覆盖
                redisTemplate.delete(CACHE_RATING_TOP1000);
                redisTemplate.opsForValue().set(CACHE_RATING_TOP1000, json, CACHE_EXPIRE_HOURS, TimeUnit.HOURS);
                log.info("  好评商品缓存完成: {} 条，耗时: {}ms", topRatedProducts.size(), System.currentTimeMillis() - start);
            } else {
                log.warn("  好评商品数据为空，跳过缓存");
            }
        } catch (Exception e) {
            log.error("  好评商品缓存失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 触发Spark离线推荐计算
     */
    private void triggerOfflineCompute() {
        try {
            log.info("[3/3] 触发Spark离线推荐计算...");
            long start = System.currentTimeMillis();
            
            var result = remoteSparkService.computeAll(new com.rec.common.dto.ComputeRequestDTO());
            
            if (result != null && result.getCode() == 200) {
                log.info("  Spark离线计算触发成功，耗时: {}ms", System.currentTimeMillis() - start);
                log.info("  计算结果: {}", result.getData());
            } else {
                log.warn("  Spark离线计算触发失败: {}", result != null ? result.getMsg() : "无响应");
            }
        } catch (Exception e) {
            log.error("  Spark离线计算触发失败: {}", e.getMessage(), e);
        }
    }
}
