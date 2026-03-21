package com.rec.rec.service.impl;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.rec.rec.domain.DO.ProductDO;
import com.rec.rec.domain.DO.ProductRateDO;
import com.rec.rec.domain.DTO.ProductDTO;
import com.rec.rec.domain.document.ContentProductRecDoc;
import com.rec.rec.domain.document.RecommendationDoc;
import com.rec.rec.domain.document.StreamProductRecDoc;
import com.rec.rec.mapper.ProductMapper;
import com.rec.rec.mapper.ProductRateMapper;
import com.rec.rec.service.RecService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.MatchOperation;
import org.springframework.data.mongodb.core.aggregation.ProjectionOperation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 推荐算法 Service 实现
 *
 * <p>三种推荐策略：</p>
 * <ol>
 *   <li>基于内容推荐：Spark 离线计算商品间余弦相似度，结果存 MongoDB content_product_rec</li>
 *   <li>热门推荐（冷启动）：基于销量、评分、评论数综合计算，结果存 MySQL product_rate</li>
 *   <li>实时流推荐：Spark Streaming 根据用户行为实时计算，结果存 MongoDB "stream_rec"</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecServiceImpl implements RecService {

    private final MongoTemplate mongoTemplate;
    private final ProductMapper productMapper;
    private final ProductRateMapper productRateMapper;
    private final StringRedisTemplate redisTemplate;

    /** 每次推荐返回的最大条数 */
    private static final int REC_LIMIT = 20;
    
    /** 默认分页大小 */
    private static final int DEFAULT_PAGE_SIZE = 20;
    
    /** 本地缓存 - 热门商品Top1000 */
    private volatile List<ProductDTO> hotProductsCache = null;
    
    /** 本地缓存 - 好评商品Top1000 */
    private volatile List<ProductDTO> topRatedCache = null;
    
    /** 本地缓存 - 商品详情缓存 */
    private final ConcurrentHashMap<Long, ProductDTO> productDetailCache = new ConcurrentHashMap<>();
    
    // Redis缓存Key
    private static final String CACHE_HOT_TOP1000 = "rec:hot:top1000";
    private static final String CACHE_RATING_TOP1000 = "rec:rating:top1000";
    private static final String CACHE_USER_REC_PREFIX = "rec:user:";
    
    /**
     * 启动时初始化本地缓存
     */
    @PostConstruct
    public void init() {
        log.info("RecServiceImpl 初始化本地缓存...");
        refreshLocalCache();
    }
    
    /**
     * 刷新本地缓存
     */
    public void refreshLocalCache() {
        try {
            // 从Redis加载热门商品
            String hotJson = redisTemplate.opsForValue().get(CACHE_HOT_TOP1000);
            if (hotJson != null) {
                hotProductsCache = JSON.parseArray(hotJson, ProductDTO.class);
                log.info("本地缓存加载热门商品: {} 条", hotProductsCache.size());
            }
            
            // 从Redis加载好评商品
            String ratingJson = redisTemplate.opsForValue().get(CACHE_RATING_TOP1000);
            if (ratingJson != null) {
                topRatedCache = JSON.parseArray(ratingJson, ProductDTO.class);
                log.info("本地缓存加载好评商品: {} 条", topRatedCache.size());
            }
        } catch (Exception e) {
            log.error("刷新本地缓存失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 基于内容推荐
     * 在商品详细页底部，根据当前商品与其他商品的内容相似度进行推荐
     */
    @Override
    public List<ProductDTO> selectContentRecProductList(Long productId) {
        // 1. 从 MongoDB 聚合查询，取 productId 对应的推荐（取消 slice 限制，获取全部以便打散）
        MatchOperation matchOp = Aggregation.match(Criteria.where("productId").is(productId.intValue()));
        ProjectionOperation projOp = Aggregation.project()
                .and("productId").as("productId")
                .and("recs").as("recs");
        Aggregation aggregation = Aggregation.newAggregation(matchOp, projOp);

        List<ContentProductRecDoc> results = mongoTemplate
                .aggregate(aggregation, ContentProductRecDoc.class, ContentProductRecDoc.class)
                .getMappedResults();

        // 2. 若 MongoDB 中无记录，降级为热门推荐
        if (results.isEmpty() || results.get(0).getRecs() == null || results.get(0).getRecs().isEmpty()) {
            log.warn("content_product_rec 中未找到 productId={} 的推荐，降级为热门推荐", productId);
            // 热门推荐已经是 20 条
            List<ProductDTO> fallback = new java.util.ArrayList<>(this.selectHotRecProductList());
            java.util.Collections.shuffle(fallback);
            return fallback;
        }

        // 3. 对推荐结果进行打散并限制数量
        List<RecommendationDoc> recs = new java.util.ArrayList<>(results.get(0).getRecs());
        java.util.Collections.shuffle(recs);
        
        // 4. 根据推荐 productId 从 MySQL 查商品详情并封装
        return recs.stream()
                .limit(REC_LIMIT)
                .map(rec -> assembleProductDTO(rec.getProductId().longValue()))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 热门商品冷启动推荐
     * 优先从本地缓存获取，缓存未命中再查数据库
     */
    @Override
    public List<ProductDTO> selectHotRecProductList() {
        // 1. 优先从本地缓存获取（微秒级响应）
        if (hotProductsCache != null && !hotProductsCache.isEmpty()) {
            List<ProductDTO> cacheCopy = new java.util.ArrayList<>(hotProductsCache);
            // 随机打散以提供新鲜感
            java.util.Collections.shuffle(cacheCopy);
            return cacheCopy.stream()
                    .limit(REC_LIMIT)
                    .collect(Collectors.toList());
        }
        
        // 2. 本地缓存未命中，查询数据库
        QueryWrapper<ProductDO> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1)
               .eq("del_flag", "0")
               .isNotNull("total_reviews")
               .orderByDesc("total_reviews")
               .last("LIMIT " + REC_LIMIT);
        List<ProductDO> products = productMapper.selectList(wrapper);

        return products.stream()
                .map(this::assembleProductDTO)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 实时流推荐（首页）
     * 优先从Redis缓存获取，无缓存时从MongoDB查询并缓存结果
     * 目标响应时间 < 50ms
     */
    @Override
    public List<ProductDTO> selectStreamRecProductList(Long userId) {
        long startTime = System.currentTimeMillis();
        
        try {
            // 2. 多路召回 (Recall)
            // 2.1 实时推荐召回 (ItemCF, from stream_rec)
            List<RecommendationDoc> streamRecs = getRecsFromMongo(userId, "stream_rec");
            
            // 2.2 离线推荐召回 (ALS, from user_rec)
            List<RecommendationDoc> alsRecs = getRecsFromMongo(userId, "user_rec");
            
            // 2.3 热门推荐召回 (TopN - 使用全量缓存千级别作为候选池)
            List<ProductDTO> hotRecsCandidatePool;
            if (hotProductsCache != null && !hotProductsCache.isEmpty()) {
                hotRecsCandidatePool = new java.util.ArrayList<>(hotProductsCache);
            } else {
                QueryWrapper<ProductDO> wrapper = new QueryWrapper<>();
                wrapper.eq("status", 1)
                       .eq("del_flag", "0")
                       .isNotNull("total_reviews")
                       .orderByDesc("total_reviews")
                       .last("LIMIT 1000");
                List<ProductDO> products = productMapper.selectList(wrapper);
                hotRecsCandidatePool = products.stream()
                        .map(this::assembleProductDTO)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList());
            }

            // 3. 多路去重与归并 (Merge & Deduplicate)
            Set<Long> existProductIds = new java.util.LinkedHashSet<>();
            List<RecommendationDoc> mergedRecs = new java.util.ArrayList<>();
            
            // 归并 ItemCF (实时流)
            if (streamRecs != null) {
                for (RecommendationDoc rec : streamRecs) {
                    if (existProductIds.add(rec.getProductId().longValue())) {
                        mergedRecs.add(rec);
                    }
                }
            }
            
            // 归并 ALS (离线)
            if (alsRecs != null) {
                for (RecommendationDoc rec : alsRecs) {
                    if (existProductIds.add(rec.getProductId().longValue())) {
                        mergedRecs.add(rec);
                    }
                }
            }

            // 归并 TopN (热门商品参与召回)
            if (hotRecsCandidatePool != null) {
                for (ProductDTO hot : hotRecsCandidatePool) {
                    if (existProductIds.add(hot.getId())) {
                        RecommendationDoc doc = new RecommendationDoc();
                        doc.setProductId(hot.getId().intValue());
                        doc.setScore(0.0); // 热门商品默认分数较低或根据业务调整
                        mergedRecs.add(doc);
                    }
                }
            }
            
            // 4. 精排 (Fine Ranking)
            // 获取所有召回候选商品的详细信息，为精排做准备
            List<ProductDTO> candidateProducts = batchAssembleProductDTO(mergedRecs);
            
            // 构建原始召回分数映射，用于精排加权
            Map<Long, Double> recallScoreMap = mergedRecs.stream()
                    .collect(Collectors.toMap(
                            rec -> rec.getProductId().longValue(),
                            rec -> rec.getScore() != null ? rec.getScore() : 0.0,
                            (v1, v2) -> Math.max(v1, v2)
                    ));

            // 采用启发式规则打分：结合基础召回分与商品固有属性（评分、热度、标签等）
            candidateProducts.sort((p1, p2) -> {
                double score1 = calculateFineRankingScore(p1, recallScoreMap.getOrDefault(p1.getId(), 0.0));
                double score2 = calculateFineRankingScore(p2, recallScoreMap.getOrDefault(p2.getId(), 0.0));
                return Double.compare(score2, score1); // 降序排序
            });
            
            // 5. 重排 (Re-ranking) - 业务规则
            // 采用自定义简单快速有效的策略：适度随机性(保证新鲜感) + 同类目打散(提升多样性)
            List<ProductDTO> result = applyBusinessRuleReRanking(candidateProducts);
            
            // 限制返回数量
            result = result.stream()
                    .limit(REC_LIMIT)
                    .collect(Collectors.toList());
            
            // 6. 如果个性化推荐数量不足，用热门推荐补齐 (TopN 兜底)
            if (result.size() < REC_LIMIT && hotRecsCandidatePool != null) {
                // 对热门商品进行随机打散，增加兜底结果的新鲜感
                List<ProductDTO> shuffledHotRecs = new java.util.ArrayList<>(hotRecsCandidatePool);
                java.util.Collections.shuffle(shuffledHotRecs);

                for (ProductDTO hot : shuffledHotRecs) {
                    if (result.size() >= REC_LIMIT) break;
                    if (existProductIds.add(hot.getId())) {
                        result.add(hot);
                    }
                }
            }

            // 无用户推荐数据（冷启动），降级为热门推荐
            if (result.isEmpty()) {
                log.info("userId={} 无个性化推荐数据，降级为热门推荐", userId);
                List<ProductDTO> fallback = new java.util.ArrayList<>(hotRecsCandidatePool);
                java.util.Collections.shuffle(fallback);
                return fallback.stream().limit(REC_LIMIT).collect(Collectors.toList());
            }
            
            long costTime = System.currentTimeMillis() - startTime;
            log.info("userId={} 推荐查询完成，返回 {} 条，总耗时: {}ms", userId, result.size(), costTime);
            
            return result;
            
        } catch (Exception e) {
            log.error("userId={} 推荐查询失败: {}", userId, e.getMessage(), e);
            // 异常时降级为热门推荐
            return this.selectHotRecProductList();
        }
    }
    
    /**
     * 精排打分：启发式加权求和
     * 简单有效的方法：结合召回分以及商品的全局统计特征
     */
    private double calculateFineRankingScore(ProductDTO product, double recallScore) {
        double score = recallScore * 10.0; // 基础召回分放大，作为基准
        
        // 1. 评分加成 (0-5分)
        if (product.getProductRating() != null) {
            score += product.getProductRating().doubleValue() * 2.0; 
        }
        
        // 2. 热度加成 (对评论数取对数，平滑差异)
        if (product.getTotalReviews() != null && product.getTotalReviews() > 0) {
            score += Math.log10(product.getTotalReviews()) * 1.5; 
        }
        
        // 3. 业务标签加成
        if (Boolean.TRUE.equals(product.getBestSeller())) {
            score += 3.0; // 畅销商品额外加分
        }
        if (Boolean.TRUE.equals(product.getHasCoupon())) {
            score += 2.0; // 有优惠券的商品更容易转化，给予加分
        }
        
        return score;
    }

    /**
     * 业务规则重排：同类目打散 + 适度随机
     */
    private List<ProductDTO> applyBusinessRuleReRanking(List<ProductDTO> sortedCandidates) {
        if (sortedCandidates == null || sortedCandidates.isEmpty()) {
            return sortedCandidates;
        }
        
        // 1. 引入适度随机性，增加新鲜感（给排名前列的商品小范围扰动）
        java.util.Random random = new java.util.Random();
        for (int i = 0; i < sortedCandidates.size() - 1; i++) {
            if (random.nextDouble() < 0.2) { // 20% 概率和后一个交换
                ProductDTO temp = sortedCandidates.get(i);
                sortedCandidates.set(i, sortedCandidates.get(i + 1));
                sortedCandidates.set(i + 1, temp);
            }
        }
        
        // 2. 同类目打散 (Category Diversity)
        // 保证连续展示的商品尽量不属于同一类目
        List<ProductDTO> result = new java.util.ArrayList<>();
        List<ProductDTO> buffer = new java.util.ArrayList<>(sortedCandidates);
        
        while (!buffer.isEmpty()) {
            if (result.isEmpty()) {
                result.add(buffer.remove(0));
            } else {
                // 获取上一个商品的类目
                String lastCategory = result.get(result.size() - 1).getProductCategory();
                
                // 在 buffer 中寻找前 N 个元素，找到第一个不同类目的
                int searchWindow = Math.min(5, buffer.size()); // 在前5个候选者中寻找
                int selectedIndex = 0; // 默认取第一个
                
                for (int i = 0; i < searchWindow; i++) {
                    String cat = buffer.get(i).getProductCategory();
                    if (cat != null && !cat.equals(lastCategory)) {
                        selectedIndex = i;
                        break;
                    }
                }
                result.add(buffer.remove(selectedIndex));
            }
        }
        
        return result;
    }

    /**
     * 批量组装商品DTO（带本地缓存优化）
     */
    private List<ProductDTO> batchAssembleProductDTO(List<RecommendationDoc> recs) {
        // 批量查询商品ID
        List<Long> productIds = recs.stream()
                .map(rec -> rec.getProductId().longValue())
                .toList();
        
        // 1. 先从本地缓存查找
        List<ProductDTO> result = productIds.stream()
                .map(productDetailCache::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        
        // 2. 缓存未命中的，批量查询数据库
        List<Long> missingIds = productIds.stream()
                .filter(id -> !productDetailCache.containsKey(id))
                .collect(Collectors.toList());
        
        if (!missingIds.isEmpty()) {
            // 批量查询
            List<ProductDO> products = productMapper.selectBatchIds(missingIds);
            for (ProductDO product : products) {
                ProductDTO dto = assembleProductDTO(product);
                if (dto != null) {
                    productDetailCache.put(product.getId(), dto);
                    result.add(dto);
                }
            }
        }
        
        return result;
    }

    private List<RecommendationDoc> getRecsFromMongo(Long userId, String collectionName) {
        Query query = Query.query(Criteria.where("userId").is(userId.intValue()));
        StreamProductRecDoc doc = mongoTemplate.findOne(query, StreamProductRecDoc.class, collectionName);
        if (doc != null && doc.getRecs() != null) {
            return doc.getRecs();
        }
        return java.util.Collections.emptyList();
    }

    /**
     * 获取好评商品列表（按评分排序）
     * 优先从本地缓存获取第一页数据
     */
    @Override
    public List<ProductDTO> selectTopRatedProductList(Integer page, Integer size) {
        if (page == null || page < 1) page = 1;
        if (size == null || size <= 0) size = DEFAULT_PAGE_SIZE;
        
        // 1. 第一页优先从本地缓存获取
        if (page == 1 && topRatedCache != null && !topRatedCache.isEmpty()) {
            return topRatedCache.stream()
                    .limit(size)
                    .collect(Collectors.toList());
        }
        
        // 2. 缓存未命中或翻页，查询数据库
        int offset = (page - 1) * size;
        QueryWrapper<ProductDO> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1)
               .eq("del_flag", "0")
               .isNotNull("product_rating")
               .orderByDesc("product_rating")
               .last(String.format("LIMIT %d OFFSET %d", size, offset));
        
        List<ProductDO> products = productMapper.selectList(wrapper);
        return products.stream()
                .map(this::assembleProductDTO)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 分页获取商品列表
     */
    @Override
    public List<ProductDTO> selectProductList(Integer page, Integer size, String category, String sort) {
        if (page == null || page < 1) page = 1;
        if (size == null || size <= 0) size = DEFAULT_PAGE_SIZE;
        
        int offset = (page - 1) * size;
        QueryWrapper<ProductDO> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1)
               .eq("del_flag", "0");
               
        if (category != null && !category.trim().isEmpty() && !"all".equalsIgnoreCase(category)) {
            wrapper.eq("product_category", category.trim());
        }

        if ("hot".equalsIgnoreCase(sort)) {
            wrapper.orderByDesc("views"); // 或 total_reviews
        } else if ("new".equalsIgnoreCase(sort)) {
            wrapper.orderByDesc("create_time");
        } else {
            wrapper.orderByDesc("id");
        }

        wrapper.last(String.format("LIMIT %d OFFSET %d", size, offset));
        
        List<ProductDO> products = productMapper.selectList(wrapper);
        return products.stream()
                .map(this::assembleProductDTO)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    } 

    /**
     * 获取所有商品分类
     */
    @Override
    public List<String> selectAllCategories() {
        QueryWrapper<ProductDO> wrapper = new QueryWrapper<>();
        wrapper.select("DISTINCT product_category")
               .isNotNull("product_category")
               .ne("product_category", "")
               .eq("status", 1)
               .eq("del_flag", "0");
        List<ProductDO> products = productMapper.selectList(wrapper);
        return products.stream()
                .map(ProductDO::getProductCategory)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 根据ID获取商品详情
     */
    @Override
    public ProductDTO selectProductById(Long id) {
        if (id == null || id <= 0) {
            return null;
        }
        return assembleProductDTO(id);
    }

    /**
     * 分页获取热门商品列表（按总评论数排序）
     * 优先从本地缓存获取第一页
     */
    @Override
    public List<ProductDTO> selectHotRecProductListWithPagination(Integer page, Integer size) {
        if (page == null || page < 1) page = 1;
        if (size == null || size <= 0) size = DEFAULT_PAGE_SIZE;
        
        // 第一页优先从本地缓存获取
        if (page == 1 && hotProductsCache != null && !hotProductsCache.isEmpty()) {
            return hotProductsCache.stream()
                    .limit(size)
                    .collect(Collectors.toList());
        }
        
        int offset = (page - 1) * size;
        QueryWrapper<ProductDO> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1)
               .eq("del_flag", "0")
               .isNotNull("total_reviews")
               .orderByDesc("total_reviews")
               .last(String.format("LIMIT %d OFFSET %d", size, offset));
        
        List<ProductDO> products = productMapper.selectList(wrapper);
        return products.stream()
                .map(this::assembleProductDTO)
                .filter(dto -> dto != null)
                .collect(Collectors.toList());
    }

    /**
     * 根据 productId 组装 ProductDTO
     *
     * @param productId 商品ID
     * @return ProductDTO
     */
    private ProductDTO assembleProductDTO(Long productId) {
        ProductDO product = productMapper.selectById(productId);
        if (product == null) {
            log.warn("商品 productId={} 不存在，跳过", productId);
            return null;
        }

        return assembleProductDTO(product);
    }

    /**
     * 根据 ProductDO 组装 ProductDTO
     *
     * @param product 商品DO对象
     * @return ProductDTO
     */
    private ProductDTO assembleProductDTO(ProductDO product) {
        if (product == null) {
            return null;
        }

        ProductDTO dto = new ProductDTO();
        BeanUtils.copyProperties(product, dto);

        // 转换 Integer 类型的布尔字段为 Boolean
        dto.setBestSeller(product.getIsBestSeller() != null && product.getIsBestSeller() == 1);
        dto.setSponsored(product.getIsSponsored() != null && product.getIsSponsored() == 1);
        dto.setHasCoupon(product.getHasCoupon() != null && product.getHasCoupon() == 1);

        return dto;
    }
}
