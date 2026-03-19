package com.rec.rec.service.impl;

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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.MatchOperation;
import org.springframework.data.mongodb.core.aggregation.ProjectionOperation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 推荐算法 Service 实现
 *
 * <p>两种推荐策略：</p>
 * <ol>
 *   <li>基于内容的离线推荐：Spark 离线计算商品间余弦相似度（TF-IDF），结果存 MongoDB content_product_rec</li>
 *   <li>实时流推荐：Spark Streaming 根据用户行为实时计算，结果存 MongoDB stream_rec</li>
 * </ol>
 * <p>冷启动降级：当以上推荐无数据时，从 MySQL product_rate 表取综合热度评分 Top N</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecServiceImpl implements RecService {

    private final MongoTemplate mongoTemplate;
    private final ProductMapper productMapper;
    private final ProductRateMapper productRateMapper;

    /** 每次推荐返回的最大条数 */
    private static final int REC_LIMIT = 4;

    /**
     * 基于内容的离线推荐
     * 在商品详细页底部，根据当前商品与其他商品的内容相似度进行推荐
     * Spark 离线计算商品 TF-IDF 内容特征后，计算余弦相似度，结果存入 MongoDB content_product_rec
     */
    @Override
    public List<ProductDTO> selectContentRecProductList(Long productId) {
        // 1. 从 MongoDB 聚合查询，取 productId 对应的 Top N 推荐
        MatchOperation matchOp = Aggregation.match(Criteria.where("productId").is(productId.intValue()));
        ProjectionOperation projOp = Aggregation.project()
                .and("productId").as("productId")
                .and("recs").slice(REC_LIMIT).as("recs");
        Aggregation aggregation = Aggregation.newAggregation(matchOp, projOp);

        List<ContentProductRecDoc> results = mongoTemplate
                .aggregate(aggregation, ContentProductRecDoc.class, ContentProductRecDoc.class)
                .getMappedResults();

        // 2. 若 MongoDB 中无记录，降级为热门商品推荐
        if (results.isEmpty() || results.get(0).getRecs() == null || results.get(0).getRecs().isEmpty()) {
            log.warn("content_product_rec 中未找到 productId={} 的推荐，降级为热门商品推荐", productId);
            return this.selectHotProductList();
        }

        // 3. 根据推荐 productId 从 MySQL 查商品详情并封装
        return results.get(0).getRecs().stream()
                .map(rec -> assembleProductDTO(rec.getProductId().longValue()))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 实时流推荐（首页）
     * 根据用户历史行为的实时兴趣得分，从 MongoDB stream_rec 集合取 Top4
     * Spark Streaming 消费 Kafka 中的用户行为事件，实时计算推荐结果并写入 MongoDB
     * 无数据时降级为热门商品推荐
     */
    @Override
    public List<ProductDTO> selectStreamRecProductList(Long userId) {
        // 1. 从 MongoDB 聚合查询用户实时推荐
        MatchOperation matchOp = Aggregation.match(Criteria.where("userId").is(userId.intValue()));
        ProjectionOperation projOp = Aggregation.project()
                .and("userId").as("userId")
                .and("recs").slice(REC_LIMIT).as("recs");
        Aggregation aggregation = Aggregation.newAggregation(matchOp, projOp);

        List<StreamProductRecDoc> results = mongoTemplate
                .aggregate(aggregation, StreamProductRecDoc.class, StreamProductRecDoc.class)
                .getMappedResults();

        // 2. 无实时推荐数据（冷启动），降级为热门商品推荐
        if (results.isEmpty() || results.get(0).getRecs() == null || results.get(0).getRecs().isEmpty()) {
            log.info("userId={} 无实时推荐数据，降级为热门商品推荐", userId);
            return this.selectHotProductList();
        }

        // 3. 封装推荐结果
        List<RecommendationDoc> recs = results.get(0).getRecs();
        return recs.stream()
                .map(rec -> assembleProductDTO(rec.getProductId().longValue()))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 冷启动热门商品推荐
     * 按综合评分降序取 Top4（基于销量、评分、评论数计算综合热度）
     * Python 导入脚本自动计算初始评分，可定时更新
     */
    @Override
    public List<ProductDTO> selectHotProductList() {
        QueryWrapper<ProductRateDO> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("rate").last("LIMIT " + REC_LIMIT);
        List<ProductRateDO> productRates = productRateMapper.selectList(wrapper);

        return productRates.stream()
                .map(rate -> assembleProductDTO(rate.getProductId()))
                .filter(Objects::nonNull)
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

        ProductDTO dto = new ProductDTO();
        BeanUtils.copyProperties(product, dto);
        dto.setBestSeller(product.getIsBestSeller() != null && product.getIsBestSeller() == 1);
        dto.setSponsored(product.getIsSponsored() != null && product.getIsSponsored() == 1);
        dto.setHasCoupon(product.getHasCoupon() != null && product.getHasCoupon() == 1);

        return dto;
    }
}
