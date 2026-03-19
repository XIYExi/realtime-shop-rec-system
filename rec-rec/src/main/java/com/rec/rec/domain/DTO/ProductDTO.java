package com.rec.rec.domain.DTO;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Amazon商品 DTO
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "Amazon商品信息")
public class ProductDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "商品ID")
    private Long id;

    @Schema(description = "商品原始标识")
    private String productId;

    @Schema(description = "商品标题")
    private String productTitle;

    @Schema(description = "商品评分（1-5）")
    private BigDecimal productRating;

    @Schema(description = "总评论数")
    private Integer totalReviews;

    @Schema(description = "上月购买量")
    private Integer purchasedLastMonth;

    @Schema(description = "折扣后价格")
    private BigDecimal discountedPrice;

    @Schema(description = "原价")
    private BigDecimal originalPrice;

    @Schema(description = "是否畅销")
    private Boolean bestSeller;

    @Schema(description = "是否赞助")
    private Boolean sponsored;

    @Schema(description = "是否有优惠券")
    private Boolean hasCoupon;

    @Schema(description = "购买框可用性")
    private String buyBoxAvailability;

    @Schema(description = "预计送达日期")
    private LocalDate deliveryDate;

    @Schema(description = "可持续性标签")
    private String sustainabilityTags;

    @Schema(description = "商品图片URL")
    private String productImageUrl;

    @Schema(description = "商品页面URL")
    private String productPageUrl;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "数据收集时间")
    private LocalDateTime dataCollectedAt;

    @Schema(description = "商品类别")
    private String productCategory;

    @Schema(description = "折扣百分比")
    private BigDecimal discountPercentage;

    @Schema(description = "浏览量")
    private Long views;

    @Schema(description = "状态：0=下架，1=上架")
    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
