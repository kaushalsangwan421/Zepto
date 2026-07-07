package com.zepto.qc.darkstore;

import com.zepto.qc.model.DarkStore;
import com.zepto.qc.repository.DarkStoreRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.data.geo.*;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
public class DarkStoreManager {

    private static final String GEO_KEY = "darkstores:geo";

    private final DarkStoreRepository darkStoreRepository;
    private final RedisTemplate<String, String> redisTemplate;

    @PostConstruct
    public void warmGeoIndexOnStartup() {
        darkStoreRepository.findAll().forEach(this::indexInRedis);
    }

    public DarkStore addStore(DarkStore store) {
        DarkStore saved = darkStoreRepository.save(store);
        indexInRedis(saved);
        return saved;
    }

    private void indexInRedis(DarkStore store) {
        redisTemplate.opsForGeo().add(GEO_KEY,
                new Point(store.getX(), store.getY()),
                String.valueOf(store.getId()));
    }

    /** Radius search in km via Redis GEO; falls back to a DB scan only if Redis is cold. */
    public List<DarkStore> getNearbyStores(double ux, double uy, double maxDistanceKm) {
        Circle within = new Circle(new Point(ux, uy), new Distance(maxDistanceKm, Metrics.KILOMETERS));
        GeoResults<RedisGeoCommands.GeoLocation<String>> results =
                redisTemplate.opsForGeo().radius(GEO_KEY, within);

        if (results == null) {
            return darkStoreRepository.findAll(); // cold-start fallback
        }

        List<Long> ids = results.getContent().stream()
                .map(r -> Long.valueOf(r.getContent().getName()))
                .toList();

        return darkStoreRepository.findAllById(ids);
    }
}
