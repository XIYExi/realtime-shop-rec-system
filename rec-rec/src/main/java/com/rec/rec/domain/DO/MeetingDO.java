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
 * 会议实体 DO
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("meeting")
@Schema(description = "会议实体")
public class MeetingDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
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

    @Schema(description = "地点ID（关联 meeting_geo 表）")
    private String location;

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

    @Schema(description = "备注")
    private String remark;
}
