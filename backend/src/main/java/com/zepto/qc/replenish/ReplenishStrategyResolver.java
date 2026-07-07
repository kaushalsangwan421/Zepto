package com.zepto.qc.replenish;

import com.zepto.qc.model.DarkStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;


@Component
@RequiredArgsConstructor
public class ReplenishStrategyResolver {

    private final Map<String, ReplenishStrategy> strategies;

    public ReplenishStrategy resolve(DarkStore store) {
        String key = switch (store.getReplenishStrategyType()) {
            case THRESHOLD -> "thresholdReplenishStrategy";
            case WEEKLY -> "weeklyReplenishStrategy";
        };
        return strategies.get(key);
    }
}
