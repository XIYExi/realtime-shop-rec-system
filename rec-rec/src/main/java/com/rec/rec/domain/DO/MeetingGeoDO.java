package com.rec.rec.domain.DO;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * 会议地理位置 DO
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("meeting_geo")
@Schema(description = "会议地理位置")
public class MeetingGeoDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "地点ID")
    private Long id;

    @Schema(description = "国家")
    private String country;

    @Schema(description = "格式化地址")
    private String formattedAddress;

    @Schema(description = "省份")
    private String province;

    @Schema(description = "城市")
    private String city;

    @Schema(description = "城市编码")
    private String citycode;

    @Schema(description = "区县")
    private String district;

    @Schema(description = "街道")
    private String street;

    @Schema(description = "门牌号")
    private String number;

    @Schema(description = "区域编码")
    private String adcode;

    @Schema(description = "坐标（经度,纬度）")
    private String location;

    @Schema(description = "删除标记")
    private String delFlag;

    @Schema(description = "创建人")
    private String createBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private Date createTime;

    @Schema(description = "更新人")
    private String updateBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private Date updateTime;
}
