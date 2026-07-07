package com.zepto.qc.kafka;

import com.zepto.qc.kafka.events.DeliveryAssignmentEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeliveryAssignmentProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topic.delivery-assignment}")
    private String topic;

    public void publish(long orderId, long darkStoreId) {
        DeliveryAssignmentEvent event = DeliveryAssignmentEvent.builder()
                .orderId(orderId)
                .darkStoreId(darkStoreId)
                .timestamp(System.currentTimeMillis())
                .build();
        kafkaTemplate.send(topic, String.valueOf(darkStoreId), event);
    }
}
