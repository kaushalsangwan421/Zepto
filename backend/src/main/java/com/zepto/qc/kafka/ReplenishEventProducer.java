package com.zepto.qc.kafka;

import com.zepto.qc.kafka.events.ReplenishTriggerEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class ReplenishEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topic.replenish-trigger}")
    private String topic;

    public void publishTrigger(long darkStoreId, Map<Integer, Integer> skuToQty) {
        ReplenishTriggerEvent event = ReplenishTriggerEvent.builder()
                .darkStoreId(darkStoreId)
                .skuToQty(skuToQty)
                .timestamp(System.currentTimeMillis())
                .build();
        kafkaTemplate.send(topic, String.valueOf(darkStoreId), event);
    }
}
