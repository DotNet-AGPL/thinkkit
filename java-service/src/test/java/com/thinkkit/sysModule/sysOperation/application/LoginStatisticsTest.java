package com.thinkkit.sysModule.sysOperation.application;

import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistory;
import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistory.LoginStatus;
import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistoryRepository;
import com.thinkkit.sysModule.sysOperation.vo.LoginHistoryManageVo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 登录统计聚合测试（不依赖 Spring / 数据库）。
 */
@DisplayName("登录统计")
class LoginStatisticsTest {

    private static UserLoginHistory history(LocalDateTime loginTime, LoginStatus status,
                                            String userCode, String loginIp,
                                            String browser, String os,
                                            UserLoginHistory.DeviceType deviceType) {
        var history = new UserLoginHistory();
        history.setLoginTime(loginTime);
        history.setLoginStatus(status);
        history.setUserCode(userCode);
        history.setLoginIp(loginIp);
        history.setBrowser(browser);
        history.setOperatingSystem(os);
        history.setDeviceType(deviceType);
        return history;
    }

    private static LocalDateTime at(String date) {
        return LocalDate.parse(date).atTime(10, 0);
    }

    private static UserLoginHistoryAppService newService(List<UserLoginHistory> records) {
        var repository = proxy(UserLoginHistoryRepository.class, method -> switch (method.getName()) {
            case "findByLoginTimeBetween" -> records;
            case "countLoginByTimeRange" -> 3L;
            default -> null;
        });
        return new UserLoginHistoryAppService(repository, null);
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Function<java.lang.reflect.Method, Object> handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> handler.apply(method));
    }

    @Test
    @DisplayName("按日期拆分成功/失败，且按日期升序")
    void splitsSuccessAndFailedByDate() {
        var histories = List.of(
                history(at("2026-11-25"), LoginStatus.SUCCESS, null, null, null, null, null),
                history(at("2026-11-25"), LoginStatus.SUCCESS, null, null, null, null, null),
                history(at("2026-11-25"), LoginStatus.FAILED, null, null, null, null, null),
                history(at("2026-11-24"), LoginStatus.FAILED, null, null, null, null, null),
                history(at("2026-11-24"), null, null, null, null, null, null));

        var dailyCounts = UserLoginHistoryAppService.buildDailyCounts(histories);

        assertEquals(2, dailyCounts.size());

        var firstDay = dailyCounts.get(0);
        assertEquals(LocalDate.parse("2026-11-24"), firstDay.getDate());
        assertEquals(2L, firstDay.getCount());
        assertEquals(0L, firstDay.getSuccessCount());
        assertEquals(1L, firstDay.getFailedCount());

        var secondDay = dailyCounts.get(1);
        assertEquals(LocalDate.parse("2026-11-25"), secondDay.getDate());
        assertEquals(3L, secondDay.getCount());
        assertEquals(2L, secondDay.getSuccessCount());
        assertEquals(1L, secondDay.getFailedCount());
    }

    @Test
    @DisplayName("空数据返回空列表")
    void emptyHistoriesProduceEmptyResult() {
        assertTrue(UserLoginHistoryAppService.buildDailyCounts(Collections.emptyList()).isEmpty());
        assertTrue(UserLoginHistoryAppService.buildDailyCounts(null).isEmpty());
    }

    @Test
    @DisplayName("活跃用户与独立 IP 按非空值去重")
    void countsDistinctActiveUsersAndIps() {
        var histories = List.of(
                history(at("2026-11-25"), LoginStatus.SUCCESS, "u1", "10.0.0.1", null, null, null),
                history(at("2026-11-25"), LoginStatus.SUCCESS, "u1", "10.0.0.1", null, null, null),
                history(at("2026-11-25"), LoginStatus.FAILED, "u2", "10.0.0.2", null, null, null),
                history(at("2026-11-25"), LoginStatus.FAILED, null, null, null, null, null));

        assertEquals(2L, UserLoginHistoryAppService.countDistinct(histories, UserLoginHistory::getUserCode));
        assertEquals(2L, UserLoginHistoryAppService.countDistinct(histories, UserLoginHistory::getLoginIp));
    }

    @Test
    @DisplayName("浏览器/操作系统/设备类型分组统计忽略空值")
    void groupsBrowserOsDeviceStatistics() {
        var histories = List.of(
                history(at("2026-11-25"), LoginStatus.SUCCESS, "u1", "1.1.1.1", "Chrome", "Windows", UserLoginHistory.DeviceType.PC),
                history(at("2026-11-25"), LoginStatus.SUCCESS, "u1", "1.1.1.1", "Chrome", "Windows", UserLoginHistory.DeviceType.PC),
                history(at("2026-11-25"), LoginStatus.FAILED, "u2", "1.1.1.2", " ", null, UserLoginHistory.DeviceType.MOBILE),
                history(at("2026-11-25"), LoginStatus.FAILED, "u2", "1.1.1.2", "Firefox", "Linux", null));

        assertEquals(Map.of("Chrome", 2L, "Firefox", 1L),
                UserLoginHistoryAppService.buildBrowserStatistics(histories));
        assertEquals(Map.of("Windows", 2L, "Linux", 1L),
                UserLoginHistoryAppService.buildOsStatistics(histories));
        assertEquals(Map.of("PC", 2L, "MOBILE", 1L),
                UserLoginHistoryAppService.buildDeviceTypeStatistics(histories));
    }

    @Test
    @DisplayName("统计响应所有字段均有值（含活跃用户/独立 IP）")
    void statisticsResponseFieldsAreAllPopulated() {
        var histories = List.of(
                history(at("2026-11-25"), LoginStatus.SUCCESS, "u1", "10.0.0.1", "Chrome", "Windows", UserLoginHistory.DeviceType.PC),
                history(at("2026-11-25"), LoginStatus.SUCCESS, "u1", "10.0.0.1", "Chrome", "Windows", UserLoginHistory.DeviceType.PC),
                history(at("2026-11-25"), LoginStatus.FAILED, "u2", "10.0.0.2", null, null, UserLoginHistory.DeviceType.MOBILE),
                history(at("2026-11-24"), null, null, null, "Firefox", "Linux", null));

        LoginHistoryManageVo.StatisticsVo statistics = newService(histories).getLoginStatistics(
                at("2026-11-01"), at("2026-11-30"));

        assertEquals(4L, statistics.getTotalLoginCount());
        assertEquals(2L, statistics.getSuccessLoginCount());
        assertEquals(1L, statistics.getFailedLoginCount());
        assertEquals(2L, statistics.getActiveUserCount());
        assertEquals(2L, statistics.getUniqueIpCount());
        assertEquals(3L, statistics.getTodayLoginCount());
        assertEquals(3L, statistics.getWeekLoginCount());
        assertEquals(3L, statistics.getMonthLoginCount());

        assertEquals(2, statistics.getDailyLoginCounts().size());
        assertEquals(2, statistics.getBrowserStatistics().size());
        assertEquals(2, statistics.getOsStatistics().size());
        assertEquals(2, statistics.getDeviceTypeStatistics().size());

        var dailySuccess = statistics.getDailyLoginCounts().stream()
                .mapToLong(LoginHistoryManageVo.DailyCountVo::getSuccessCount)
                .sum();
        var dailyFailed = statistics.getDailyLoginCounts().stream()
                .mapToLong(LoginHistoryManageVo.DailyCountVo::getFailedCount)
                .sum();
        assertEquals(statistics.getSuccessLoginCount(), dailySuccess);
        assertEquals(statistics.getFailedLoginCount(), dailyFailed);
    }
}
