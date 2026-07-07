package com.zepto.qc.service;

import com.zepto.qc.kafka.events.OrderPlacedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;

import java.time.Duration;


@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final StringRedisTemplate redisTemplate;

    @Async("fanOutExecutor")
    public void notifyOrderConfirmed(OrderPlacedEvent event) {
        String key = "notif:sent:" + event.getOrderId();
        Boolean firstTime = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofHours(24));
        if (!Boolean.TRUE.equals(firstTime)) {
            log.debug("Skipping duplicate notification for orderId={}", event.getOrderId());
            return;
        }
        // integration point: SMS/push provider call goes here.
        log.info("Notified user={} order={} confirmed, total={}", event.getUserId(), event.getOrderId(), event.getTotal());
    }
}
