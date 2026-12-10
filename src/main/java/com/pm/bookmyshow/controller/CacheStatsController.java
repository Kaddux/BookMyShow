package com.pm.bookmyshow.controller;

import com.github.benmanes.caffeine.cache.stats.CacheStats;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/cache")
public class CacheStatsController {

    private final CaffeineCacheManager caffeineCacheManager;

    public CacheStatsController(CaffeineCacheManager caffeineCacheManager) {
        this.caffeineCacheManager = caffeineCacheManager;
    }

    @GetMapping("/stats")
    ResponseEntity<CacheStatsResponse> stats() {
        CaffeineCache cache = (CaffeineCache) caffeineCacheManager.getCache("trendingEvents");
        if (cache == null) {
            return ResponseEntity.notFound().build();
        }

        cache.getNativeCache().cleanUp();
        CacheStats stats = cache.getNativeCache().stats();

        return ResponseEntity.ok(new CacheStatsResponse(
                "trendingEvents",
                cache.getNativeCache().estimatedSize(),
                stats.requestCount(),
                stats.hitCount(),
                stats.missCount(),
                stats.hitRate(),
                stats.missRate(),
                stats.evictionCount(),
                stats.loadSuccessCount(),
                stats.loadFailureCount(),
                stats.totalLoadTime()
        ));
    }

    public record CacheStatsResponse(
            String cache,
            long estimatedSize,
            long requestCount,
            long hitCount,
            long missCount,
            double hitRate,
            double missRate,
            long evictionCount,
            long loadSuccessCount,
            long loadFailureCount,
            long totalLoadTime
    ) {
    }
}
