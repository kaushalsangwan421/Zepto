package com.zepto.qc.kafka.events;

import lombok.*;

import java.io.Serializable;
import java.util.Map;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ReplenishTriggerEvent implements Serializable {
    private Long darkStoreId;
    private Map<Integer, Integer> skuToQty;
    private long timestamp;
}
