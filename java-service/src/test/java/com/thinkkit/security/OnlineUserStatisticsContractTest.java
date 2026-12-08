package com.thinkkit.security;

import com.thinkkit.sysModule.sysOperation.infrastructure.mapper.UserLoginHistoryMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 在线用户统计契约测试：PC / 手机 / 平板数量需与设备分组一致。
 */
@DisplayName("在线用户统计")
class OnlineUserStatisticsContractTest {

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Function<java.lang.reflect.Method, Object> handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> handler.apply(method));
    }

    @Test
    @DisplayName("由设备分组派生 PC/手机/平板数量")
    void derivesPcMobileTabletCounts() {
        var mapper = proxy(UserLoginHistoryMapper.class, method -> switch (method.getName()) {
            case "countOnlineSessions" -> 6L;
            case "countOnlineUsers" -> 4L;
            case "countOnlineByDeviceType" -> Map.of("PC", 3L, "MOBILE", 2L, "TABLET", 1L);
            default -> null;
        });

        var statistics = new OnlineUserCacheService(mapper).getStatistics();

        assertEquals(Long.valueOf(6L), statistics.getTotalCount());
        assertEquals(Long.valueOf(6L), statistics.getSessionCount());
        assertEquals(Long.valueOf(4L), statistics.getUserCount());
        assertEquals(Long.valueOf(3L), statistics.getPcCount());
        assertEquals(Long.valueOf(2L), statistics.getMobileCount());
        assertEquals(Long.valueOf(1L), statistics.getTabletCount());
        assertEquals(3, statistics.getDeviceTypeStatistics().size());
    }

    @Test
    @DisplayName("无设备数据时三项均为 0（不为 null）")
    void defaultsToZeroWhenNoDeviceData() {
        var mapper = proxy(UserLoginHistoryMapper.class, method -> switch (method.getName()) {
            case "countOnlineSessions" -> 0L;
            case "countOnlineUsers" -> 0L;
            case "countOnlineByDeviceType" -> Map.of();
            default -> null;
        });

        var statistics = new OnlineUserCacheService(mapper).getStatistics();

        assertEquals(Long.valueOf(0L), statistics.getPcCount());
        assertEquals(Long.valueOf(0L), statistics.getMobileCount());
        assertEquals(Long.valueOf(0L), statistics.getTabletCount());
    }
}
