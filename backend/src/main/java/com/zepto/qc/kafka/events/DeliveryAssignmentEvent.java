package com.zepto.qc.kafka.events;

import lombok.*;

import java.io.Serializable;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DeliveryAssignmentEvent implements Serializable {
    private Long orderId;
    private Long darkStoreId;
    private long timestamp;
}
