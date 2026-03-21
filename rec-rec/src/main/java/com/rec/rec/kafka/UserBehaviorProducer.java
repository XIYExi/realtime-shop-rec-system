package com.rec.rec.kafka;

import com.alibaba.fastjson2.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户行为事件 Kafka 生产者
 * 推荐接口被调用时发送曝光事件，供 Spark Streaming 消费
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserBehaviorProducer {

    /** Kafka Topic */
    public static final String TOPIC = "rec-user-behavior";

    private final KafkaTemplate<String, String> kafkaTemplate;

    /**
     * 发送用户行为事件
     *
     * @param userId    用户ID
     * @param productId 商品ID
     * @param eventType 事件类型（click=点击, favorite=收藏, cart=加购物车）
     */
    @Async
    public void sendBehaviorEvent(Long userId, Long productId, String eventType) {
        Map<String, Object> event = new HashMap<>();
        event.put("userId", userId);
        event.put("productId", productId);
        event.put("eventType", eventType);
        event.put("timestamp", Instant.now().toEpochMilli());

        String message = JSON.toJSONString(event);
        kafkaTemplate.send(TOPIC, String.valueOf(userId), message)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.debug("行为事件发送成功: userId={}, productId={}, type={}",
                                userId, productId, eventType);
                    } else {
                        log.error("行为事件发送失败: {}", ex.getMessage());
                    }
                });
    }
}
