package com.thinkkit.security;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistory;
import com.thinkkit.sysModule.sysOperation.infrastructure.mapper.UserLoginHistoryMapper;
import com.thinkkit.sysModule.sysUser.vo.OnlineUserManageVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 在线用户缓存服务
 *
 * <p>基于数据库的在线用户管理：</p>
 * <ul>
 *   <li>在线用户数据持久化在 sys_user_login_history 表</li>
 *   <li>在线条件：logout_time IS NULL AND token_expire_time > NOW()</li>
 *   <li>服务重启后数据不丢失</li>
 * </ul>
 **/
@Slf4j
@Service
@RequiredArgsConstructor
public class OnlineUserCacheService {

    private final UserLoginHistoryMapper userLoginHistoryMapper;

    /**
     * 分页查询在线用户
     *
     * @param pageNum    页码
     * @param pageSize   每页大小
     * @param username   用户名（可选，模糊查询）
     * @param phone      手机号（可选，模糊查询）
     * @param deviceType 设备类型（可选）
     * @return 分页结果
     */
    public Page<OnlineUserManageVo.UserVo> getOnlineUsers(int pageNum, int pageSize, String username, String phone, String deviceType) {
        var page = new Page<UserLoginHistory>(pageNum, pageSize);
        
        var result = userLoginHistoryMapper.selectOnlineUsersPage(page, username, phone, deviceType);

        var dtoPage = new Page<OnlineUserManageVo.UserVo>(pageNum, pageSize, result.getTotal());
        dtoPage.setRecords(convertToDTOList(result.getRecords()));
        return dtoPage;
    }

    /**
     * 获取在线用户统计信息
     *
     * @return 统计信息
     */
    public OnlineUserManageVo.StatisticsVo getStatistics() {
        var statistics = new OnlineUserManageVo.StatisticsVo();

        var sessionCount = userLoginHistoryMapper.countOnlineSessions();
        var userCount = userLoginHistoryMapper.countOnlineUsers();
        var deviceStats = userLoginHistoryMapper.countOnlineByDeviceType();
        if (deviceStats == null) {
            deviceStats = Map.of();
        }

        statistics.setSessionCount(sessionCount);
        statistics.setUserCount(userCount);
        statistics.setTotalCount(sessionCount);
        statistics.setDeviceTypeStatistics(deviceStats);
        statistics.setPcCount(deviceStats.getOrDefault("PC", 0L));
        statistics.setMobileCount(deviceStats.getOrDefault("MOBILE", 0L));
        statistics.setTabletCount(deviceStats.getOrDefault("TABLET", 0L));

        return statistics;
    }

    /**
     * 强制下线指定会话
     *
     * <p>优先从数据库查询处理</p>
     *
     * @param tokenId Token标识
     * @return 是否成功
     */
    public boolean forceLogout(String tokenId) {
        if (tokenId == null || tokenId.isEmpty()) {
            return false;
        }

        var history = userLoginHistoryMapper.selectTokenInfoByTokenId(tokenId);
        if (history != null && history.getLogoutTime() == null) {
            userLoginHistoryMapper.updateLogoutTimeByTokenId(tokenId, LocalDateTime.now());
            log.info("强制下线会话: tokenId={}, userCode={}", tokenId, history.getUserCode());
            return true;
        }
        log.debug("强制下线失败，会话不存在或已登出: tokenId={}", tokenId);
        return false;
    }

    /**
     * 强制下线指定用户的所有会话
     *
     * @param userCode 用户ID
     * @return 被下线的会话数
     */
    public int forceLogoutByUserCode(String userCode) {
        if (userCode == null) {
            return 0;
        }

        var count = userLoginHistoryMapper.updateLogoutTimeByUserCode(userCode, LocalDateTime.now());
        log.info("强制下线用户所有会话: userCode={}, count={}", userCode, count);
        return count;
    }

    /**
     * 获取在线用户数量
     *
     * @return 在线用户数
     */
    public long getOnlineUserCount() {
        return userLoginHistoryMapper.countOnlineUsers();
    }

    /**
     * 获取在线会话数量
     *
     * @return 在线会话数
     */
    public long getOnlineSessionCount() {
        return userLoginHistoryMapper.countOnlineSessions();
    }

    /**
     * 获取指定用户的在线会话数
     *
     * @param userCode 用户ID
     * @return 会话数
     */
    public int getUserSessionCount(String userCode) {
        if (userCode == null) {
            return 0;
        }
        return userLoginHistoryMapper.countUserOnlineSessions(userCode);
    }

    /**
     * 转换为 DTO
     */
    private OnlineUserManageVo.UserVo convertToDTO(UserLoginHistory history) {
        var dto = new OnlineUserManageVo.UserVo();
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
        dto.setTokenId(history.getTokenId());
        dto.setLastAccessTime(history.getLastAccessTime());
        dto.setTokenExpireTime(history.getTokenExpireTime());

        if (history.getLoginTime() != null) {
            var minutes = Duration.between(history.getLoginTime(), LocalDateTime.now()).toMinutes();
            dto.setOnlineDuration(minutes);
        }

        return dto;
    }

    /**
     * 转换为 DTO 列表
     */
    private List<OnlineUserManageVo.UserVo> convertToDTOList(List<UserLoginHistory> histories) {
        return histories.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
}
