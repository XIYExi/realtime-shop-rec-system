package com.rec.rec.kafka;

import com.alibaba.fastjson2.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户行为事件 Kafka 生产者
 * 推荐接口被调用时发送暴光事件，供 Spark Streaming 消费
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserBehaviorProducer {

    /** Kafka Topic */
    public static final String TOPIC = "user-behavior";

    private final KafkaTemplate<String, String> kafkaTemplate;

    /**
     * 发送用户行为事件
     *
     * @param userId    用户ID
     * @param productId 商品ID
     * @param eventType 事件类型（impression=暴光, click=点击, rate=评分）
     */
    public void sendBehaviorEvent(Long userId, Long productId, String eventType) {
        try {
            Map<String, Object> event = new HashMap<>();
            event.put("userId", userId);
            event.put("productId", productId);
            event.put("eventType", eventType);
            event.put("timestamp", Instant.now().getEpochSecond());

            // Spark Streaming期望的消息格式: userId|productId|score|timestamp
            // 暴光事件默认评分为3.0（中性）
            double score = eventType.equals("impression") ? 3.0 : 4.0;
            String streamMessage = String.format("%d|%d|%.1f|%d",
                    userId, productId, score, Instant.now().getEpochSecond());

            // 发送 JSON 事件（用于日志）
            String jsonMessage = JSON.toJSONString(event);
            kafkaTemplate.send(TOPIC, String.valueOf(userId), streamMessage)
                    .whenComplete((result, ex) -> {
                        if (ex == null) {
                            log.debug("行为事件发送成功: userId={}, productId={}, type={}",
                                    userId, productId, eventType);
                        } else {
                            log.error("行为事件发送失败: {}", ex.getMessage());
                        }
                    });
        } catch (Exception e) {
            log.error("发送行为事件异常: userId={}, productId={}, error={}", userId, productId, e.getMessage());
        }
    }
}
