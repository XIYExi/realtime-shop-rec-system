package com.rec.rec.kafka;

import com.alibaba.fastjson2.JSON;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 用户行为事件 Kafka 消费者
 * 监听 rec-user-behavior Topic，记录行为日志，为 Spark Streaming 实时推荐提供数据入口
 */
@Slf4j
@Component
public class UserBehaviorConsumer {

    /**
     * 消费用户行为事件
     * 当前实现：记录日志；扩展点：可触发实时特征更新、更新 Redis 用户画像等
     *
     * @param record Kafka 消息记录
     */
    @KafkaListener(
            topics = UserBehaviorProducer.TOPIC,
            groupId = "rec-behavior-consumer-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onMessage(ConsumerRecord<String, String> record) {
        try {
            String value = record.value();
            Map<?, ?> event = JSON.parseObject(value, Map.class);

            Long userId = Long.parseLong(String.valueOf(event.get("userId")));
            Long productId = Long.parseLong(String.valueOf(event.get("productId")));
            String eventType = String.valueOf(event.get("eventType"));
            Long timestamp = Long.parseLong(String.valueOf(event.get("timestamp")));

            log.info("收到行为事件: userId={}, productId={}, eventType={}, timestamp={}",
                    userId, productId, eventType, timestamp);

            // 扩展点：此处可将行为数据写入 Redis / 触发实时画像更新
            // 例如：userProfileService.updateBehavior(userId, productId, eventType);

        } catch (Exception e) {
            log.error("处理行为事件失败: offset={}, value={}, error={}",
                    record.offset(), record.value(), e.getMessage());
        }
    }
}
