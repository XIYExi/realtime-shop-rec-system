package com.rec.rec.kafka;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * 用户行为事件 Kafka 消费者
 * 监听 user-behavior Topic，记录行为日志，为 Spark Streaming 实时推荐提供数据入口
 */
@Slf4j
@Component
public class UserBehaviorConsumer {

    /**
     * 消费用户行为事件
     * 消息格式：userId|productId|score|timestamp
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
            // 消息格式: userId|productId|score|timestamp
            String[] parts = value.split("\\|");
            if (parts.length >= 4) {
                long userId = Long.parseLong(parts[0].trim());
                long productId = Long.parseLong(parts[1].trim());
                double score = Double.parseDouble(parts[2].trim());
                long timestamp = Long.parseLong(parts[3].trim());

                log.info("收到行为事件: userId={}, productId={}, score={}, timestamp={}",
                        userId, productId, score, timestamp);

                // 扩展点：此处可将行为数据写入 Redis 为 Spark Streaming 提供实时数据
                // 例如：jedis.lpush("rec:rating:user:" + userId, productId + ":" + score);
            } else {
                log.warn("行为事件格式错误: {}", value);
            }
        } catch (Exception e) {
            log.error("处理行为事件失败: offset={}, value={}, error={}",
                    record.offset(), record.value(), e.getMessage());
        }
    }
}
