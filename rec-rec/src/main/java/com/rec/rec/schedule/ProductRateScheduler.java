package com.rec.rec.schedule;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.rec.rec.domain.DO.ProductDO;
import com.rec.rec.domain.DO.ProductRateDO;
import com.rec.rec.mapper.ProductMapper;
import com.rec.rec.mapper.ProductRateMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商品综合评分定时更新任务
 * 定期根据商品评分、销量、评论数重新计算综合热度评分
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductRateScheduler {

    private final ProductMapper productMapper;
    private final ProductRateMapper productRateMapper;

    /**
     * 每天凌晨2点更新商品综合评分
     * 算法：rating/5*0.4 + reviews归一化*0.3 + purchased_last_month归一化*0.3
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void updateProductRates() {
        log.info("开始更新商品综合评分...");

        try {
            // 查询所有上架商品
            QueryWrapper<ProductDO> productWrapper = new QueryWrapper<>();
            productWrapper.eq("status", 1).eq("del_flag", "0");
            List<ProductDO> products = productMapper.selectList(productWrapper);

            if (products.isEmpty()) {
                log.warn("没有可用商品，跳过评分更新");
                return;
            }

            // 计算最大值（用于归一化）
            int maxReviews = products.stream()
                    .mapToInt(p -> p.getTotalReviews() != null ? p.getTotalReviews() : 0)
                    .max().orElse(1);
            int maxPurchased = products.stream()
                    .mapToInt(p -> p.getPurchasedLastMonth() != null ? p.getPurchasedLastMonth() : 0)
                    .max().orElse(1);

            int updated = 0;
            for (ProductDO product : products) {
                double ratingNorm = product.getProductRating() != null
                        ? product.getProductRating().doubleValue() / 5.0 : 0.6;
                double reviewsNorm = maxReviews > 0
                        ? (double) (product.getTotalReviews() != null ? product.getTotalReviews() : 0) / maxReviews : 0;
                double purchasedNorm = maxPurchased > 0
                        ? (double) (product.getPurchasedLastMonth() != null ? product.getPurchasedLastMonth() : 0) / maxPurchased : 0;

                // 综合评分 = 评分*0.4 + 评论归一化*0.3 + 购买量归一化*0.3
                double rate = ratingNorm * 0.4 + reviewsNorm * 0.3 + purchasedNorm * 0.3;

                // 更新或插入评分
                QueryWrapper<ProductRateDO> wrapper = new QueryWrapper<>();
                wrapper.eq("product_id", product.getId());
                ProductRateDO existing = productRateMapper.selectOne(wrapper);

                if (existing != null) {
                    existing.setRate(BigDecimal.valueOf(rate));
                    productRateMapper.updateById(existing);
                } else {
                    ProductRateDO rateDO = new ProductRateDO();
                    rateDO.setProductId(product.getId());
                    rateDO.setRate(BigDecimal.valueOf(rate));
                    productRateMapper.insert(rateDO);
                }
                updated++;
            }

            log.info("商品综合评分更新完成，共处理 {} 条", updated);
        } catch (Exception e) {
            log.error("商品评分更新失败: {}", e.getMessage(), e);
        }
    }
}
