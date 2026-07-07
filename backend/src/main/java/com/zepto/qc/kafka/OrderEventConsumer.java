package com.zepto.qc.kafka;

import com.zepto.qc.kafka.events.OrderPlacedEvent;
import com.zepto.qc.service.DeliveryDispatchService;
import com.zepto.qc.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;


@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventConsumer {

    private final DeliveryDispatchService deliveryDispatchService;
    private final NotificationService notificationService;

    @KafkaListener(topics = "${app.kafka.topic.order-placed}", groupId = "order-fanout-group")
    public void onOrderPlaced(OrderPlacedEvent event) {
        log.info("Consumed order.placed for orderId={} darkStoreId={}", event.getOrderId(), event.getDarkStoreId());
        notificationService.notifyOrderConfirmed(event);
        deliveryDispatchService.assignDeliveryPartner(event.getOrderId(), event.getDarkStoreId());
    }
}
