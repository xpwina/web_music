package com.music.player.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 随机顺序缓存：同一 seed 得到同一条确定性随机 ID 序列，供分页接口跨页复用。
 */
@Service
public class RandomOrderCache {

    private static final long TTL_MILLIS = 30L * 60 * 1000;

    private static final int MAX_ENTRIES = 200;

    private final Map<String, Entry> cache = new ConcurrentHashMap<String, Entry>();

    /**
     * 获取指定业务域 + seed 的随机顺序；未命中时加载 ID 列表并按 seed 洗牌。
     * 注意：loader 返回的 ID 列表顺序必须稳定（建议按 id 升序），否则同一 seed 结果不稳定。
     */
    public List<Long> order(String scope, long seed, Supplier<List<Long>> loader) {
        long now = System.currentTimeMillis();
        String key = scope + ":" + seed;
        Entry entry = cache.get(key);
        if (entry != null && entry.expireAt > now) {
            return entry.ids;
        }

        List<Long> ids = new ArrayList<Long>(loader.get());
        Collections.shuffle(ids, new Random(seed));
        List<Long> result = Collections.unmodifiableList(ids);
        cache.put(key, new Entry(result, now + TTL_MILLIS));
        evictIfNeeded(now);
        return result;
    }

    private void evictIfNeeded(long now) {
        if (cache.size() <= MAX_ENTRIES) {
            return;
        }
        cache.entrySet().removeIf(entry -> entry.getValue().expireAt <= now);
        if (cache.size() <= MAX_ENTRIES) {
            return;
        }
        List<String> staleKeys = cache.entrySet().stream()
                .sorted(Comparator.comparingLong(entry -> entry.getValue().expireAt))
                .limit(cache.size() - MAX_ENTRIES)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
        staleKeys.forEach(cache::remove);
    }

    private static final class Entry {

        private final List<Long> ids;

        private final long expireAt;

        private Entry(List<Long> ids, long expireAt) {
            this.ids = ids;
            this.expireAt = expireAt;
        }
    }
}
