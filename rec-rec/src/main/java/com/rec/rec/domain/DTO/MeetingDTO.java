package com.rec.rec.domain.DTO;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * 会议推荐响应 DTO（包含完整地理位置信息）
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "会议推荐响应")
public class MeetingDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "会议ID")
    private Long id;

    @Schema(description = "会议标题")
    private String title;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "开始时间")
    private Date beginTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "结束时间")
    private Date endTime;

    @Schema(description = "地理位置详情")
    private MeetingGeoDTO location;

    @Schema(description = "会议封面/链接")
    private String url;

    @Schema(description = "浏览量")
    private Long views;

    @Schema(description = "会议主题类型ID")
    private Long type;

    @Schema(description = "会议状态")
    private Long status;

    @Schema(description = "会议开展类型")
    private Long meetingType;

    @Schema(description = "创建人")
    private String createBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private Date createTime;

    @Schema(description = "备注")
    private String remark;
}
