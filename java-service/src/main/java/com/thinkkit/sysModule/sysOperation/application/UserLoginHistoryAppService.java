package com.thinkkit.sysModule.sysOperation.application;

import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistory.DeviceType;
import com.thinkkit.sysModule.sysOperation.vo.LoginHistoryManageVo;
import com.thinkkit.sysModule.sysOperation.dto.LoginHistoryManageDto;
import com.thinkkit.sysModule.sysUser.domain.User;
import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistory;
import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistoryRepository;
import com.thinkkit.security.TokenBlacklistService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.apache.commons.lang3.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserLoginHistoryAppService {

    private final UserLoginHistoryRepository userLoginHistoryRepository;
    private final TokenBlacklistService tokenBlacklistService;

    private static final long JWT_EXPIRATION_MS = 86400000L;
    private static final Pattern BROWSER_PATTERN = Pattern.compile(
            "(Chrome|Firefox|Safari|Edge|Edg|Opera|OPR|MSIE|Trident|Brave|Vivaldi)/([\\d.]+)");
    private static final Pattern OS_PATTERN = Pattern.compile(
            "(Windows NT|Windows|Mac OS X|MacOS|Linux|Android|iOS|iPhone|iPad|Ubuntu)/?([\\d._]*)");

    @Transactional
    public UserLoginHistory recordLoginSuccess(User user, HttpServletRequest request, String tokenId) {
        var history = UserLoginHistory.success(user.getCode(), user.getUsername(), user.getPhone());
        history.setUserCode(user.getCode());

        var userAgent = request.getHeader("User-Agent");
        var ipAddress = getClientIpAddress(request);

        history.setLoginIp(ipAddress);
        history.setUserAgent(userAgent);
        history.setTokenId(tokenId);

        if (StringUtils.isNotBlank(userAgent)) {
            parseUserAgent(userAgent, history);
        }

        history.setDeviceType(detectDeviceType(userAgent));

        var now = LocalDateTime.now();
        history.setLastAccessTime(now);
        history.setTokenExpireTime(now.plusHours(24));

        userLoginHistoryRepository.insert(history);
        log.debug("记录用户登录成功: username={}, ip={}", user.getUsername(), ipAddress);

        return history;
    }

    @Transactional
    public void recordLogout(String tokenId) {
        if (!StringUtils.isNotBlank(tokenId)) {
            return;
        }
        var rows = userLoginHistoryRepository.updateLogoutTimeByTokenId(tokenId, LocalDateTime.now());
        if (rows > 0) {
            log.debug("记录用户登出: tokenId={}", tokenId);
        }
    }

    @Transactional
    public void recordLogout(Long historyId) {
        if (historyId == null) {
            return;
        }
        var rows = userLoginHistoryRepository.updateLogoutTime(historyId, LocalDateTime.now());
        if (rows > 0) {
            log.debug("记录用户登出: historyId={}", historyId);
        }
    }

    public IPage<LoginHistoryManageVo.LogVo> queryLoginHistoryPage(LoginHistoryManageDto.QueryDto request) {
        var page = new Page<UserLoginHistory>(request.getPageNum(), request.getPageSize());

        var historyPage = userLoginHistoryRepository.selectLoginHistoryPage(
                page,
                request.getUserCode(),
                request.getUsername(),
                request.getPhone(),
                request.getLoginStatus(),
                request.getStartTime(),
                request.getEndTime(),
                request.getDeviceType()
        );

        return historyPage.convert(this::convertToDTO);
    }

    public List<LoginHistoryManageVo.LogVo> getRecentLoginHistory(String userCode, Integer limit) {
        if (userCode == null || limit == null || limit <= 0) {
            return Collections.emptyList();
        }
        var histories = userLoginHistoryRepository.selectRecentByUserCode(userCode, limit);
        return convertToDTOList(histories);
    }

    public LoginHistoryManageVo.LogVo getLastLoginHistory(String userCode) {
        if (userCode == null) {
            return null;
        }
        var history = userLoginHistoryRepository.selectLastLoginByUserCode(userCode);
        return convertToDTO(history);
    }

    public IPage<LoginHistoryManageVo.LogVo> getMyLoginHistory(String userCode, Integer pageNum, Integer pageSize) {
        var request = new LoginHistoryManageDto.QueryDto();
        request.setUserCode(userCode);
        request.setPageNum(pageNum != null ? pageNum : 1);
        request.setPageSize(pageSize != null ? pageSize : 10);
        return queryLoginHistoryPage(request);
    }

    public List<LoginHistoryManageVo.LogVo> getActiveSessions(String userCode) {
        if (userCode == null) {
            return Collections.emptyList();
        }
        var histories = userLoginHistoryRepository.selectActiveSessions(userCode);
        return convertToDTOList(histories);
    }

    public LoginHistoryManageVo.LogVo getActiveSessionByTokenId(String tokenId) {
        if (tokenId == null || tokenId.isEmpty()) {
            return null;
        }
        var history = userLoginHistoryRepository.selectActiveSessionByTokenId(tokenId);
        return history != null ? convertToDTO(history) : null;
    }

    @Transactional
    public void forceLogout(Long historyId, String operatorCode) {
        var history = userLoginHistoryRepository.selectTokenInfoById(historyId);
        if (history == null) {
            throw new BusinessException(404, "登录记录不存在");
        }
        if (history.getLogoutTime() != null) {
            throw new BusinessException(400, "该会话已登出");
        }

        userLoginHistoryRepository.updateBlacklistById(historyId);

        if (history.getTokenId() != null && !history.getTokenId().isEmpty()) {
            tokenBlacklistService.addToBlacklist(history.getTokenId(), history.getLoginTime());
        }

        log.info("强制用户下线: historyId={}, tokenId={}, operatorCode={}", historyId, history.getTokenId(), operatorCode);
    }

    public LoginHistoryManageVo.StatisticsVo getLoginStatistics(LocalDateTime startTime, LocalDateTime endTime) {
        var statistics = new LoginHistoryManageVo.StatisticsVo();

        var records = userLoginHistoryRepository.findByLoginTimeBetween(startTime, endTime);

        statistics.setTotalLoginCount((long) records.size());
        statistics.setSuccessLoginCount(countByStatus(records, UserLoginHistory.LoginStatus.SUCCESS));
        statistics.setFailedLoginCount(countByStatus(records, UserLoginHistory.LoginStatus.FAILED));
        statistics.setActiveUserCount(countDistinct(records, UserLoginHistory::getUserCode));
        statistics.setUniqueIpCount(countDistinct(records, UserLoginHistory::getLoginIp));

        var todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        var todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);
        statistics.setTodayLoginCount(
                userLoginHistoryRepository.countLoginByTimeRange(todayStart, todayEnd, null));

        var weekStart = todayStart.minusDays(LocalDate.now().getDayOfWeek().getValue() - 1);
        statistics.setWeekLoginCount(
                userLoginHistoryRepository.countLoginByTimeRange(weekStart, todayEnd, null));

        var monthStart = LocalDateTime.of(LocalDate.now().withDayOfMonth(1), LocalTime.MIN);
        statistics.setMonthLoginCount(
                userLoginHistoryRepository.countLoginByTimeRange(monthStart, todayEnd, null));

        statistics.setDailyLoginCounts(buildDailyCounts(records));
        statistics.setBrowserStatistics(buildBrowserStatistics(records));
        statistics.setOsStatistics(buildOsStatistics(records));
        statistics.setDeviceTypeStatistics(buildDeviceTypeStatistics(records));

        return statistics;
    }

    @Transactional
    public int cleanupOldRecords(LocalDateTime beforeDate) {
        if (beforeDate == null) {
            return 0;
        }
        var count = userLoginHistoryRepository.deleteByCreateTimeBefore(beforeDate);
        log.info("清理登录历史记录: 清理了 {} 条记录", count);
        return count;
    }

    public LoginHistoryManageVo.LogVo convertToDTO(UserLoginHistory history) {
        if (history == null) {
            return null;
        }

        var dto = new LoginHistoryManageVo.LogVo();
        dto.setId(history.getId());
        dto.setUserCode(history.getUserCode());
        dto.setUsername(history.getUsername());
        dto.setPhone(history.getPhone());
        dto.setLoginTime(history.getLoginTime());
        dto.setLoginIp(history.getLoginIp());
        dto.setLoginLocation(history.getLoginLocation());
        dto.setBrowser(history.getBrowser());
        dto.setBrowserVersion(history.getBrowserVersion());
        dto.setOperatingSystem(history.getOperatingSystem());
        dto.setDeviceType(history.getDeviceType());
        dto.setLoginStatus(history.getLoginStatus());
        dto.setFailReason(history.getFailReason());
        dto.setLogoutTime(history.getLogoutTime());
        dto.setTokenId(history.getTokenId());
        dto.setUserAgent(history.getUserAgent());
        dto.setCreateTime(history.getCreateTime());

        if (history.getLoginTime() != null) {
            var endTime = history.getLogoutTime() != null
                    ? history.getLogoutTime()
                    : LocalDateTime.now();
            var minutes = Duration.between(history.getLoginTime(), endTime).toMinutes();
            dto.setOnlineDuration(minutes);
        }

        return dto;
    }

    public List<LoginHistoryManageVo.LogVo> convertToDTOList(List<UserLoginHistory> histories) {
        if (histories == null || histories.isEmpty()) {
            return Collections.emptyList();
        }
        return histories.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public List<String> getUsernameSuggestions(String keyword, Long limit) {
        if (!StringUtils.isNotBlank(keyword)) {
            return Collections.emptyList();
        }
        return userLoginHistoryRepository.selectUsernameSuggestions(keyword, limit);
    }

    public long countOnlineUsers() {
        var count = userLoginHistoryRepository.countOnlineUsers();
        return count != null ? count : 0L;
    }

    public long countOnlineSessions() {
        var count = userLoginHistoryRepository.countOnlineSessions();
        return count != null ? count : 0L;
    }

    @Transactional
    public void forceLogoutByUserCode(String userCode, String operatorCode) {
        if (userCode == null) {
            throw new BusinessException(400, "用户ID不能为空");
        }

        var sessionCount = countUserOnlineSessions(userCode);
        if (sessionCount == 0) {
            throw new BusinessException(400, "该用户当前没有在线会话");
        }

        var onlineTokens = userLoginHistoryRepository.selectOnlineTokenInfosByUserCode(userCode);

        for (var token : onlineTokens) {
            if (token.getTokenId() != null && !token.getTokenId().isEmpty()) {
                tokenBlacklistService.addToBlacklist(token.getTokenId(), token.getLoginTime());
            }
        }

        var rows = userLoginHistoryRepository.updateBlacklistByUserCode(userCode);

        log.info("强制用户下线: userCode={}, operatorCode={}, 影响会话数={}, 黑名单Token数={}",
                userCode, operatorCode, rows, onlineTokens.size());
    }

    public int countUserOnlineSessions(String userCode) {
        if (userCode == null) {
            return 0;
        }
        var count = userLoginHistoryRepository.countUserOnlineSessions(userCode);
        return count != null ? count : 0;
    }

    private String getClientIpAddress(HttpServletRequest request) {
        var xForwardedFor = request.getHeader("X-Forwarded-For");
        if (StringUtils.isNotBlank(xForwardedFor)) {
            return xForwardedFor.split(",")[0].trim();
        }

        var xRealIp = request.getHeader("X-Real-IP");
        if (StringUtils.isNotBlank(xRealIp)) {
            return xRealIp;
        }

        return request.getRemoteAddr();
    }

    private void parseUserAgent(String userAgent, UserLoginHistory history) {
        var browserMatcher = BROWSER_PATTERN.matcher(userAgent);
        if (browserMatcher.find()) {
            var browser = browserMatcher.group(1);
            var version = browserMatcher.group(2);

            browser = normalizeBrowserName(browser);

            history.setBrowser(browser);
            history.setBrowserVersion(version);
        }

        var osMatcher = OS_PATTERN.matcher(userAgent);
        if (osMatcher.find()) {
            var os = osMatcher.group(1);
            var version = osMatcher.group(2);

            os = normalizeOsName(os);

            history.setOs(os);
            history.setOperatingSystem(os + (StringUtils.isNotBlank(version) ? " " + version : ""));
        }
    }

    private String normalizeBrowserName(String browser) {
        var lowerBrowser = browser.toLowerCase();
        switch (lowerBrowser) {
            case "edg":
                return "Edge";
            case "opr":
                return "Opera";
            case "trident":
                return "IE";
            default:
                return browser.substring(0, 1).toUpperCase() + browser.substring(1).toLowerCase();
        }
    }

    private String normalizeOsName(String os) {
        var lowerOs = os.toLowerCase();
        switch (lowerOs) {
            case "windows nt":
                return "Windows";
            case "mac os x":
            case "macos":
                return "macOS";
            case "iphone":
            case "ipad":
                return "iOS";
            default:
                return os.substring(0, 1).toUpperCase() + os.substring(1).toLowerCase();
        }
    }

    private DeviceType detectDeviceType(String userAgent) {
        if (!StringUtils.isNotBlank(userAgent)) {
            return DeviceType.PC;
        }

        var ua = userAgent.toLowerCase();

        if (ua.contains("miniprogramenv") || ua.contains("miniprogram")) {
            return DeviceType.MINI_PROGRAM;
        }

        if (ua.contains("alipayclient") && ua.contains("miniprogram")) {
            return DeviceType.MINI_PROGRAM;
        }

        if (ua.contains("dingtalk") && (ua.contains("miniprogram") || ua.contains("ddwebview"))) {
            return DeviceType.MINI_PROGRAM;
        }

        if (ua.contains("lark") && ua.contains("miniprogram")) {
            return DeviceType.MINI_PROGRAM;
        }

        if (ua.contains("micromessenger")) {
            return DeviceType.APP;
        }
        if (ua.contains("dingtalk") && !ua.contains("miniprogram")) {
            return DeviceType.APP;
        }
        if (ua.contains("lark") || ua.contains("feishu")) {
            return DeviceType.APP;
        }

        if (ua.contains("tablet") || ua.contains("ipad")) {
            return DeviceType.TABLET;
        }

        if (ua.contains("mobile") || ua.contains("android") || ua.contains("iphone")) {
            return DeviceType.MOBILE;
        }

        return DeviceType.PC;
    }

    /**
     * 按登录状态统计条数
     */
    static long countByStatus(List<UserLoginHistory> histories, UserLoginHistory.LoginStatus status) {
        return histories.stream()
                .filter(h -> status.equals(h.getLoginStatus()))
                .count();
    }

    /**
     * 统计指定字段的去重数量（空白值不计入）
     */
    static long countDistinct(List<UserLoginHistory> histories, Function<UserLoginHistory, String> getter) {
        return histories.stream()
                .map(getter)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .count();
    }

    /**
     * 按日期聚合每日登录次数，并拆分成功/失败次数
     *
     * @param histories 登录历史（loginStatus 允许为 null）
     * @return 按日期升序排列的每日统计
     */
    static List<LoginHistoryManageVo.DailyCountVo> buildDailyCounts(List<UserLoginHistory> histories) {
        if (histories == null || histories.isEmpty()) {
            return new ArrayList<>();
        }

        var dateCountMap = histories.stream()
                .collect(Collectors.groupingBy(
                        h -> h.getLoginTime().toLocalDate(),
                        Collectors.counting()
                ));

        var successCountMap = histories.stream()
                .filter(UserLoginHistory::isSuccess)
                .collect(Collectors.groupingBy(
                        h -> h.getLoginTime().toLocalDate(),
                        Collectors.counting()
                ));

        var failedCountMap = histories.stream()
                .filter(h -> UserLoginHistory.LoginStatus.FAILED.equals(h.getLoginStatus()))
                .collect(Collectors.groupingBy(
                        h -> h.getLoginTime().toLocalDate(),
                        Collectors.counting()
                ));

        return dateCountMap.keySet().stream()
                .sorted()
                .map(date -> {
                    var count = new LoginHistoryManageVo.DailyCountVo();
                    count.setDate(date);
                    count.setCount(dateCountMap.getOrDefault(date, 0L));
                    count.setSuccessCount(successCountMap.getOrDefault(date, 0L));
                    count.setFailedCount(failedCountMap.getOrDefault(date, 0L));
                    return count;
                })
                .collect(Collectors.toList());
    }

    /**
     * 按浏览器分组统计（空值不计入）
     */
    static Map<String, Long> buildBrowserStatistics(List<UserLoginHistory> histories) {
        return histories.stream()
                .filter(h -> StringUtils.isNotBlank(h.getBrowser()))
                .collect(Collectors.groupingBy(UserLoginHistory::getBrowser, Collectors.counting()));
    }

    /**
     * 按操作系统分组统计（空值不计入）
     */
    static Map<String, Long> buildOsStatistics(List<UserLoginHistory> histories) {
        return histories.stream()
                .filter(h -> StringUtils.isNotBlank(h.getOperatingSystem()))
                .collect(Collectors.groupingBy(UserLoginHistory::getOperatingSystem, Collectors.counting()));
    }

    /**
     * 按设备类型分组统计（空值不计入）
     */
    static Map<String, Long> buildDeviceTypeStatistics(List<UserLoginHistory> histories) {
        return histories.stream()
                .filter(h -> h.getDeviceType() != null)
                .collect(Collectors.groupingBy(h -> h.getDeviceType().getValue(), Collectors.counting()));
    }
}
