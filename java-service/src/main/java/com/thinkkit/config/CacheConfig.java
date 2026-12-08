package com.thinkkit.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {
    /**
     * 缓存过期时间（秒），默认1分钟
     */
    @Value("${spring.cache.expire-seconds:60}")
    private long expireSeconds;

    /**
     * 缓存最大权重（字节），默认100MB
     */
    @Value("${spring.cache.maximum-weight:104857600}")
    private long maximumWeight;

    @Bean
    public CacheManager cacheManager() {
        var caffeine = Caffeine.newBuilder()
                .expireAfterWrite(expireSeconds, TimeUnit.SECONDS)
                .maximumWeight(maximumWeight)
                .weigher((key, value) -> {
                    if (value instanceof java.util.Collection) {
                        return ((java.util.Collection<?>) value).size();
                    }
                    if (value instanceof String) {
                        return ((String) value).length();
                    }
                    return 1;
                });
        var cacheManager = new CaffeineCacheManager();
        cacheManager.setCaffeine(caffeine);
        return cacheManager;
    }

    @Bean
    @Override
    public KeyGenerator keyGenerator() {
        return (Object target, Method method, Object... params) -> {
            var className = target.getClass().getName();
            var methodName = method.getName();
            if (params.length == 0) {
                return className + "." + methodName + "()";
            }
            var paramStr = Arrays.stream(params).map(p -> {
                if (p == null) {
                    return "null";
                }
                if (p.getClass().isArray()) {
                    return Arrays.toString((Object[]) p);
                }
                var name = p.getClass().getSimpleName();
                return name + "=" + p;
            }).reduce((a, b) -> a + "," + b).orElse("");
            return className + "." + methodName + "(" + paramStr + ")";
        };
    }
}
