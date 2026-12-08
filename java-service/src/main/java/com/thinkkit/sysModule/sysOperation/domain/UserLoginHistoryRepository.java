package com.thinkkit.sysModule.sysOperation.domain;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.repository.BaseRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** UserLoginHistory 仓储（领域接口） */
public interface UserLoginHistoryRepository extends BaseRepository<UserLoginHistory> {
    IPage<UserLoginHistory> selectLoginHistoryPage( Page<UserLoginHistory> page, String userCode, String username, String phone, UserLoginHistory.LoginStatus loginStatus, LocalDateTime startTime, LocalDateTime endTime, String deviceType);
    List<UserLoginHistory> selectRecentByUserCode(String userCode, Integer limit);
    UserLoginHistory selectLastLoginByUserCode(String userCode);
    Long countLoginByUserCode(String userCode, UserLoginHistory.LoginStatus loginStatus);
    Long countLoginByTimeRange(LocalDateTime startTime, LocalDateTime endTime, UserLoginHistory.LoginStatus loginStatus);
    int updateLogoutTime(Long id, LocalDateTime logoutTime);
    int updateLogoutTimeByTokenId(String tokenId, LocalDateTime logoutTime);
    List<UserLoginHistory> selectActiveSessions(String userCode);
    UserLoginHistory selectActiveSessionByTokenId(String tokenId);
    int batchInsert(List<UserLoginHistory> histories);
    List<String> selectUsernameSuggestions(String keyword, Long limit);
    IPage<UserLoginHistory> selectOnlineUsersPage( Page<UserLoginHistory> page, String username, String phone, String deviceType);
    Long countOnlineSessions();
    Long countOnlineUsers();
    java.util.Map<String, Long> countOnlineByDeviceType();
    Integer countUserOnlineSessions(String userCode);
    int updateLastAccessTimeByTokenId(String tokenId, LocalDateTime lastAccessTime);
    int updateTokenExpireTime(String tokenId, LocalDateTime tokenExpireTime);
    int updateLogoutTimeByUserCode(String userCode, LocalDateTime logoutTime);
    int batchUpdateLogoutTime(List<Long> ids, LocalDateTime logoutTime);
    List<UserLoginHistory> selectBlacklistedTokens(LocalDateTime minLoginTime);
    int updateBlacklistById(Long id);
    int updateBlacklistByUserCode(String userCode);
    UserLoginHistory selectTokenInfoById(Long id);
    UserLoginHistory selectTokenInfoByTokenId(String tokenId);
    List<UserLoginHistory> selectOnlineTokenInfosByUserCode(String userCode);
    List<UserLoginHistory> findByLoginTimeBetween(LocalDateTime start, LocalDateTime end);
    List<UserLoginHistory> findWithBrowserBetween(LocalDateTime start, LocalDateTime end);
    List<UserLoginHistory> findWithOsBetween(LocalDateTime start, LocalDateTime end);
    List<UserLoginHistory> findWithDeviceBetween(LocalDateTime start, LocalDateTime end);
    int deleteByCreateTimeBefore(LocalDateTime time);
}