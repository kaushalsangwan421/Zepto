package com.zepto.qc.kafka.events;

import lombok.*;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * Published after an order is durably committed in Postgres. Consumers
 * (notification, delivery-assignment, analytics) fan out from this single
 * event instead of the order-placement request itself calling each of them
 * synchronously — that decoupling is what keeps checkout latency flat as we
 * add more downstream consumers over time (e.g. adding a fraud-check
 * consumer next quarter shouldn't slow down checkout at all).
 */
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OrderPlacedEvent implements Serializable {
    private Long orderId;
    private Long userId;
    private Long darkStoreId;
    private Map<Integer, Integer> skuToQty;
    private double total;
    private long timestamp;
}
