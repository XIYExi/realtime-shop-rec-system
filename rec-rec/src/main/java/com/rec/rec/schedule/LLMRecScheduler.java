package com.rec.rec.schedule;

import com.alibaba.fastjson2.JSON;
import com.rec.common.core.R;
import com.rec.rec.config.Prompt;
import com.rec.rec.domain.DO.MeetingRateDO;
import com.rec.rec.feign.RemoteLLMService;
import com.rec.rec.mapper.MeetingRateMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * LLM 会议权重同步定时任务
 *
 * <p>算法流程：</p>
 * <ol>
 *   <li>从 Redis 缓存中取全量会议列表（由外部任务提前同步到 "rec:meeting:list"）</li>
 *   <li>为每个会议调用 LLM 服务打分（0~100）</li>
 *   <li>计算：加权和 = views 归一化 × 0.6 + LLM 分数归一化 × 0.4</li>
 *   <li>对加权和应用 Softmax，得到最终 rate</li>
 *   <li>清空 meeting_rate 表后重新插入</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LLMRecScheduler {

    private final RemoteLLMService remoteLLMService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final MeetingRateMapper meetingRateMapper;

    /** Redis 中全量会议列表的 Key */
    private static final String MEETING_LIST_KEY = "rec:meeting:list";

    /** Redis 中评分结果的缓存 Key */
    private static final String RATE_RESULT_KEY = "rec:meeting:rate";

    /** views 权重 */
    private static final double WEIGHT_VIEWS = 0.6;

    /** LLM 分数权重 */
    private static final double WEIGHT_SCORE = 0.4;

    /**
     * 定时同步会议权重
     * 每天 20:00 执行一次（也可手动调用）
     */
    @Scheduled(cron = "0 0 20 * * ?")
    public void synchronizeMeetingWeights() {
        log.info("开始同步会议 LLM 权重...");

        // 1. 从 Redis 获取会议列表缓存
        Object cacheData = redisTemplate.opsForValue().get(MEETING_LIST_KEY);
        if (cacheData == null) {
            log.warn("Redis 中未找到会议列表缓存 key={}，跳过同步", MEETING_LIST_KEY);
            return;
        }

        List<Map> meetingList = JSON.parseArray(JSON.toJSONString(cacheData), Map.class);
        if (meetingList == null || meetingList.isEmpty()) {
            log.warn("会议列表为空，跳过同步");
            return;
        }

        // 2. 调用 LLM 为每个会议打分，收集 views + score
        List<Map<String, Object>> scored = new ArrayList<>();
        for (Map meeting : meetingList) {
            try {
                String question = Prompt.SCORE_PROMPT;
                String prompt = String.format(
                        "当前会议信息【%s】，当前会议会议主题【%s】，当前会议开展类型【%s】",
                        meeting.get("title"), meeting.get("type"), meeting.get("meetingType")
                );

                R<String> result = remoteLLMService.chat(question, prompt);
                double llmScore = Double.parseDouble(result.getData() != null ? result.getData() : "50");
                double views = Double.parseDouble(String.valueOf(meeting.getOrDefault("views", "0")));

                Map<String, Object> item = new HashMap<>();
                item.put("id", meeting.get("id"));
                item.put("views", views);
                item.put("score", llmScore);
                scored.add(item);

                log.debug("会议 id={} title={} LLM分数={}", meeting.get("id"), meeting.get("title"), llmScore);
            } catch (Exception e) {
                log.error("会议 id={} 打分失败: {}", meeting.get("id"), e.getMessage());
            }
        }

        if (scored.isEmpty()) {
            log.warn("所有会议打分均失败，跳过写库");
            return;
        }

        // 3. 计算加权 Softmax
        List<Double> rates = calculateSoftmaxRates(scored, WEIGHT_VIEWS, WEIGHT_SCORE);

        // 4. 清空评分表并重新插入
        meetingRateMapper.clearMeetingRate();
        for (int i = 0; i < scored.size(); i++) {
            MeetingRateDO rateDO = new MeetingRateDO();
            rateDO.setMeetingId(Long.parseLong(String.valueOf(scored.get(i).get("id"))));
            rateDO.setRate(new BigDecimal(String.valueOf(rates.get(i))));
            meetingRateMapper.insert(rateDO);
            scored.get(i).put("rate", rates.get(i));
        }

        // 5. 缓存评分结果
        redisTemplate.opsForValue().set(RATE_RESULT_KEY, scored, 1, TimeUnit.DAYS);
        log.info("会议 LLM 权重同步完成，共处理 {} 条", scored.size());
    }

    /**
     * 手动刷新（供 Controller 调用触发）
     */
    public void manualSync() {
        synchronizeMeetingWeights();
    }

    /**
     * 计算加权 + Softmax 评分
     *
     * <p>步骤：</p>
     * <ol>
     *   <li>对 views 做 Min-Max 归一化</li>
     *   <li>对 LLM score 做归一化（已知 [0,100]）</li>
     *   <li>加权求和：weight_views × views_norm + weight_score × score_norm</li>
     *   <li>Softmax 归一化</li>
     * </ol>
     */
    private List<Double> calculateSoftmaxRates(List<Map<String, Object>> data,
                                                double weightViews, double weightScore) {
        // 归一化 views（Min-Max）
        double minViews = data.stream()
                .mapToDouble(m -> Double.parseDouble(String.valueOf(m.get("views"))))
                .min().orElse(0);
        double maxViews = data.stream()
                .mapToDouble(m -> Double.parseDouble(String.valueOf(m.get("views"))))
                .max().orElse(1);
        double viewsRange = maxViews - minViews;
        if (viewsRange == 0) viewsRange = 1;

        // LLM score 范围 [0, 100]
        double scoreRange = 100.0;

        // 加权求和
        List<Double> weightedSums = new ArrayList<>();
        for (Map<String, Object> item : data) {
            double views = Double.parseDouble(String.valueOf(item.get("views")));
            double score = Double.parseDouble(String.valueOf(item.get("score")));
            double normalizedViews = (views - minViews) / viewsRange;
            double normalizedScore = score / scoreRange;
            weightedSums.add(normalizedViews * weightViews + normalizedScore * weightScore);
        }

        // Softmax
        return softmax(weightedSums);
    }

    /**
     * Softmax 函数（数值稳定版，减去最大值防溢出）
     */
    private List<Double> softmax(List<Double> values) {
        double max = values.stream().mapToDouble(Double::doubleValue).max().orElse(0);
        double sumExp = values.stream().mapToDouble(v -> Math.exp(v - max)).sum();

        List<Double> result = new ArrayList<>();
        for (Double v : values) {
            result.add(Math.exp(v - max) / sumExp);
        }
        return result;
    }
}
