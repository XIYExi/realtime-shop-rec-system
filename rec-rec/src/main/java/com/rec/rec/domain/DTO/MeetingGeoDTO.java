package com.rec.rec.domain.DTO;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * 地理位置 DTO
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "会议地理位置信息")
public class MeetingGeoDTO implements Serializable {

    private static final long serialVersionUID = 1L;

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

    @Schema(description = "坐标（经度,纬度）")
    private String location;
}
