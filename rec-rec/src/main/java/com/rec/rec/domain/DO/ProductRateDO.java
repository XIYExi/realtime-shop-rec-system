package com.rec.rec.domain.DO;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品综合评分实体 DO
 * 用于冷启动推荐
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("product_rate")
@Schema(description = "商品综合评分实体")
public class ProductRateDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id;

    @Schema(description = "商品ID")
    private Long productId;

    @Schema(description = "综合评分（基于销量、评分、评论数计算）")
    private BigDecimal rate;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
