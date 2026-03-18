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

/**
 * 会议综合评分 DO（LLM打分 × 权重 + views归一化 × 权重，经 Softmax 处理）
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("meeting_rate")
@Schema(description = "会议综合评分")
public class MeetingRateDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id;

    @Schema(description = "会议ID")
    private Long meetingId;

    @Schema(description = "综合评分（Softmax 归一化后的加权得分）")
    private BigDecimal rate;
}
