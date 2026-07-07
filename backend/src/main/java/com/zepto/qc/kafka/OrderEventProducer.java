package com.zepto.qc.kafka;

import com.zepto.qc.kafka.events.OrderPlacedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topic.order-placed}")
    private String topic;

    /**
     * Key = darkStoreId, not orderId. Kafka guarantees ordering only within a
     * partition, and all messages with the same key land on the same
     * partition — so every event for one store is processed in order by one
     * consumer thread, while events for different stores parallelize freely
     * across partitions/consumers.
     */
    public void publishOrderPlaced(OrderPlacedEvent event) {
        kafkaTemplate.send(topic, String.valueOf(event.getDarkStoreId()), event);
    }
}
