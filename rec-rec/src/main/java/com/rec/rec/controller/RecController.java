package com.rec.rec.controller;

import com.rec.common.core.R;
import com.rec.rec.domain.DTO.MeetingDTO;
import com.rec.rec.kafka.UserBehaviorProducer;
import com.rec.rec.schedule.LLMRecScheduler;
import com.rec.rec.service.RecService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 推荐算法 Controller
 */
@Tag(name = "推荐算法接口", description = "内容推荐、LLM统计推荐、实时流推荐")
@RestController
@RequestMapping("/rec")
@RequiredArgsConstructor
@Validated
public class RecController {

    private final RecService recService;
    private final LLMRecScheduler llmRecScheduler;
    private final UserBehaviorProducer userBehaviorProducer;

    /**
     * 基于内容推荐
     * 用于会议详细页底部"相似会议推荐"模块
     * Spark 离线计算会议内容余弦相似度，结果存入 MongoDB content_meeting_rec
     *
     * @param meetingId 当前会议ID
     * @return 最多 4 条相似会议
     */
    @Operation(
            summary = "基于内容推荐",
            description = "根据会议ID，从 MongoDB 中取相似度 Top4 推荐，无数据时降级为 LLM 统计推荐"
    )
    @GetMapping("/content")
    public R<List<MeetingDTO>> contentRec(
            @Parameter(description = "当前会议ID", required = true)
            @RequestParam @NotNull Long meetingId) {
        List<MeetingDTO> result = recService.selectContentRecMeetingList(meetingId);
        // 发送曝光事件到 Kafka（userId 从 Header 解析，此处演示用 -1 占位）
        result.stream()
                .filter(m -> m != null && m.getId() != null)
                .forEach(m -> userBehaviorProducer.sendBehaviorEvent(-1L, m.getId(), "impression"));
        return R.ok(result);
    }

    /**
     * LLM 统计冷启动推荐
     * 用于新用户无历史行为时的首页推荐
     * 综合 LLM打分 × 0.4 + views归一化 × 0.6，经 Softmax 后得到综合评分 Top4
     *
     * @return 最多 4 条热门优质会议
     */
    @Operation(
            summary = "LLM 统计冷启动推荐",
            description = "返回综合评分（LLM×0.4 + views×0.6 + Softmax）Top4 会议，适用于冷启动场景"
    )
    @GetMapping("/llm-static")
    public R<List<MeetingDTO>> llmStaticRec() {
        List<MeetingDTO> result = recService.selectStaticLLMRecMeetingList();
        return R.ok(result);
    }

    /**
     * 实时流推荐
     * 用于首页个性化推荐
     * Spark Streaming 根据用户实时行为计算兴趣得分，结果存入 MongoDB "stream rec"
     * 若用户无历史数据（冷启动），自动降级为 LLM 统计推荐
     *
     * @param userId 用户ID
     * @return 最多 4 条个性化推荐会议
     */
    @Operation(
            summary = "实时流推荐",
            description = "根据用户ID，从 MongoDB stream rec 集合取 Top4 个性化推荐，无数据时降级为冷启动"
    )
    @GetMapping("/stream")
    public R<List<MeetingDTO>> streamRec(
            @Parameter(description = "用户ID", required = true)
            @RequestParam @NotNull Long userId) {
        List<MeetingDTO> result = recService.selectStreamRecMeetingList(userId);
        // 发送曝光事件到 Kafka
        result.stream()
                .filter(m -> m != null && m.getId() != null)
                .forEach(m -> userBehaviorProducer.sendBehaviorEvent(userId, m.getId(), "impression"));
        return R.ok(result);
    }

    /**
     * 手动触发会议权重同步
     * 调用 LLM 为所有会议打分，重新计算 meeting_rate 表
     * 正常情况由定时任务（每天 20:00）自动执行
     *
     * @return 操作结果
     */
    @Operation(
            summary = "手动触发会议权重同步",
            description = "触发 LLM 打分 + Softmax 权重计算，更新 meeting_rate 表（需管理员权限）"
    )
    @PostMapping("/sync-rate")
    public R<Void> syncRate() {
        llmRecScheduler.manualSync();
        return R.ok("会议权重同步已触发", null);
    }

    /**
     * 缓存会议列表到 Redis（供 LLM 定时任务使用）
     *
     * @param userId 用户ID（用于透传验证）
     * @return 操作结果
     */
    @Operation(
            summary = "为 Agent 提供推荐列表",
            description = "供 Agent 模块调用，根据 userId 返回推荐会议列表（直接透传实时流推荐结果）"
    )
    @GetMapping("/for-agent")
    public List<MeetingDTO> recForAgent(
            @Parameter(description = "用户ID", required = true)
            @RequestParam @NotNull Long userId) {
        return recService.selectStreamRecMeetingList(userId);
    }
}
