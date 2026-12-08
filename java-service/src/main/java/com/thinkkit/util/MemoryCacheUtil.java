package com.thinkkit.util;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class MemoryCacheUtil {
    private static ConcurrentHashMap<String, ConcurrentHashMap<String, CacheModel>> partitionCacheBox = new ConcurrentHashMap<>(1024);

    static {
        var singleThreadExecutor = Executors.newSingleThreadExecutor();

        singleThreadExecutor.execute(() -> {
            synchronized (MemoryCacheUtil.class) {
                while (true) {
                    partitionCacheBox.values().forEach(item -> {
                        var rmKeys = item.keySet().stream().filter(m -> item.get(m).ExpireTime.compareTo(LocalDateTime.now()) < 0).collect(Collectors.toList());

                        rmKeys.forEach(m -> item.remove(m));
                    });

                    var rmPartitions = partitionCacheBox.keySet().stream().filter(m -> partitionCacheBox.get(m).isEmpty()).collect(Collectors.toList());

                    rmPartitions.forEach(m -> partitionCacheBox.remove(m));

                    try {
                        Thread.sleep(1000 * 10);
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                }
            }
        });
    }

    public static void SetCache(Class<?> clazz, String method, Map<String, Object> params, Object value, long seconds) {
        var partition = clazz.getName();
        var cacheKey = method +"("+ params.keySet().stream().map(key->key+"="+String.valueOf(params.get(key))).collect(Collectors.joining(","))+")";

        SetCache(partition, cacheKey, value, seconds);
    }

    public static CacheModel GetCache(Class<?> clazz, String method, Map<String, Object> params) {
        var partition = clazz.getName();
        var cacheKey = method +"("+ params.keySet().stream().map(key->key+"="+String.valueOf(params.get(key))).collect(Collectors.joining(","))+")";

        return GetCache(partition, cacheKey);
    }

    public static void SetCache(
            String partition,
            String key,
            Object value,
            long seconds) {
        if (!partitionCacheBox.containsKey(partition)) {
            partitionCacheBox.put(partition, new ConcurrentHashMap<>(1024));
        }

        partitionCacheBox.get(partition).put(key, new CacheModel(value, seconds));
    }

    public static CacheModel GetCache(
            String partition,
            String key) {
        if (!partitionCacheBox.containsKey(partition)) {
            return null;
        }

        var cacheBox = partitionCacheBox.getOrDefault(partition, CacheModel.EmptyPartition);

        if (!cacheBox.containsKey(key)) {
            return null;
        }

        var cacheItem = cacheBox.getOrDefault(key, CacheModel.Empty);

        if (cacheItem.ExpireTime.isBefore(LocalDateTime.now())) {
            cacheItem.Value = null;
        }

        return cacheItem;
    }

    public static void FreePartition(
            String partition) {
        if (!partitionCacheBox.containsKey(partition)) {
            return;
        }

        synchronized (MemoryCacheUtil.class) {
            partitionCacheBox.remove(partition);
        }
    }

    public static List<String> GetPartitions() {
        return partitionCacheBox.keySet().stream().collect(Collectors.toList());
    }

    public static List<String> GetPartitionKeys(
            String partition) {
        if (!partitionCacheBox.containsKey(partition)) {
            return null;
        }

        return new ArrayList<>(partitionCacheBox.get(partition).keySet());
    }

    public static boolean ExistPartition(String partition) {
        return partitionCacheBox.containsKey(partition);
    }

    public static class CacheModel {
        private static CacheModel Empty = new CacheModel();
        private static ConcurrentHashMap<String, CacheModel> EmptyPartition  = new ConcurrentHashMap<>(0);

        private Object Value = null;

        private LocalDateTime ExpireTime = LocalDateTime.MIN;

        private CacheModel() {
        }

        private CacheModel(Object value, long seconds) {
            this.Value = value;

            if (seconds > 0) {
                this.ExpireTime = LocalDateTime.now().plusSeconds(seconds);
            }
        }

        public  Object getValue() {
            return Value;
        }
    }
}
