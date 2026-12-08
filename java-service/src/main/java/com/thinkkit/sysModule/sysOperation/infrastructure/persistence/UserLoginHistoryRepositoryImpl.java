package com.thinkkit.sysModule.sysOperation.infrastructure.persistence;

import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistory;
import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistoryRepository;
import com.thinkkit.sysModule.sysOperation.infrastructure.mapper.UserLoginHistoryMapper;
import org.springframework.stereotype.Repository;
import java.util.Map;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.List;

/** UserLoginHistory 仓储实现 */
@Repository
public class UserLoginHistoryRepositoryImpl extends BaseRepositoryImpl<UserLoginHistory, UserLoginHistoryMapper> implements UserLoginHistoryRepository {

    public UserLoginHistoryRepositoryImpl(UserLoginHistoryMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public IPage<UserLoginHistory> selectLoginHistoryPage( Page<UserLoginHistory> page, String userCode, String username, String phone, UserLoginHistory.LoginStatus loginStatus, LocalDateTime startTime, LocalDateTime endTime, String deviceType) {
        return mapper.selectLoginHistoryPage(page, userCode, username, phone, loginStatus, startTime, endTime, deviceType);
    }

    @Override
    public List<UserLoginHistory> selectRecentByUserCode(String userCode, Integer limit) {
        return mapper.selectRecentByUserCode(userCode, limit);
    }

    @Override
    public UserLoginHistory selectLastLoginByUserCode(String userCode) {
        return mapper.selectLastLoginByUserCode(userCode);
    }

    @Override
    public Long countLoginByUserCode(String userCode, UserLoginHistory.LoginStatus loginStatus) {
        return mapper.countLoginByUserCode(userCode, loginStatus);
    }

    @Override
    public Long countLoginByTimeRange(LocalDateTime startTime, LocalDateTime endTime, UserLoginHistory.LoginStatus loginStatus) {
        return mapper.countLoginByTimeRange(startTime, endTime, loginStatus);
    }

    @Override
    public int updateLogoutTime(Long id, LocalDateTime logoutTime) {
        return mapper.updateLogoutTime(id, logoutTime);
    }

    @Override
    public int updateLogoutTimeByTokenId(String tokenId, LocalDateTime logoutTime) {
        return mapper.updateLogoutTimeByTokenId(tokenId, logoutTime);
    }

    @Override
    public List<UserLoginHistory> selectActiveSessions(String userCode) {
        return mapper.selectActiveSessions(userCode);
    }

    @Override
    public UserLoginHistory selectActiveSessionByTokenId(String tokenId) {
        return mapper.selectActiveSessionByTokenId(tokenId);
    }

    @Override
    public int batchInsert(List<UserLoginHistory> histories) {
        return mapper.batchInsert(histories);
    }

    @Override
    public List<String> selectUsernameSuggestions(String keyword, Long limit) {
        return mapper.selectUsernameSuggestions(keyword, limit);
    }

    @Override
    public IPage<UserLoginHistory> selectOnlineUsersPage( Page<UserLoginHistory> page, String username, String phone, String deviceType) {
        return mapper.selectOnlineUsersPage(page, username, phone, deviceType);
    }

    @Override
    public Long countOnlineSessions() {
        return mapper.countOnlineSessions();
    }

    @Override
    public Long countOnlineUsers() {
        return mapper.countOnlineUsers();
    }

    @Override
    public java.util.Map<String, Long> countOnlineByDeviceType() {
        return mapper.countOnlineByDeviceType();
    }

    @Override
    public Integer countUserOnlineSessions(String userCode) {
        return mapper.countUserOnlineSessions(userCode);
    }

    @Override
    public int updateLastAccessTimeByTokenId(String tokenId, LocalDateTime lastAccessTime) {
        return mapper.updateLastAccessTimeByTokenId(tokenId, lastAccessTime);
    }

    @Override
    public int updateTokenExpireTime(String tokenId, LocalDateTime tokenExpireTime) {
        return mapper.updateTokenExpireTime(tokenId, tokenExpireTime);
    }

    @Override
    public int updateLogoutTimeByUserCode(String userCode, LocalDateTime logoutTime) {
        return mapper.updateLogoutTimeByUserCode(userCode, logoutTime);
    }

    @Override
    public int batchUpdateLogoutTime(List<Long> ids, LocalDateTime logoutTime) {
        return mapper.batchUpdateLogoutTime(ids, logoutTime);
    }

    @Override
    public List<UserLoginHistory> selectBlacklistedTokens(LocalDateTime minLoginTime) {
        return mapper.selectBlacklistedTokens(minLoginTime);
    }

    @Override
    public int updateBlacklistById(Long id) {
        return mapper.updateBlacklistById(id);
    }

    @Override
    public int updateBlacklistByUserCode(String userCode) {
        return mapper.updateBlacklistByUserCode(userCode);
    }

    @Override
    public UserLoginHistory selectTokenInfoById(Long id) {
        return mapper.selectTokenInfoById(id);
    }

    @Override
    public UserLoginHistory selectTokenInfoByTokenId(String tokenId) {
        return mapper.selectTokenInfoByTokenId(tokenId);
    }

    @Override
    public List<UserLoginHistory> selectOnlineTokenInfosByUserCode(String userCode) {
        return mapper.selectOnlineTokenInfosByUserCode(userCode);
    }

    @Override
    public List<UserLoginHistory> findByLoginTimeBetween(LocalDateTime start, LocalDateTime end) {
        var w = new MPJLambdaWrapper<UserLoginHistory>().between(UserLoginHistory::getLoginTime, start, end).orderByAsc(UserLoginHistory::getLoginTime);
        return mapper.selectList(w);
    }

    @Override
    public List<UserLoginHistory> findWithBrowserBetween(LocalDateTime start, LocalDateTime end) {
        var w = new MPJLambdaWrapper<UserLoginHistory>().between(UserLoginHistory::getLoginTime, start, end).isNotNull(UserLoginHistory::getBrowser);
        return mapper.selectList(w);
    }

    @Override
    public List<UserLoginHistory> findWithOsBetween(LocalDateTime start, LocalDateTime end) {
        var w = new MPJLambdaWrapper<UserLoginHistory>().between(UserLoginHistory::getLoginTime, start, end).isNotNull(UserLoginHistory::getOperatingSystem);
        return mapper.selectList(w);
    }

    @Override
    public List<UserLoginHistory> findWithDeviceBetween(LocalDateTime start, LocalDateTime end) {
        var w = new MPJLambdaWrapper<UserLoginHistory>().between(UserLoginHistory::getLoginTime, start, end).isNotNull(UserLoginHistory::getDeviceType);
        return mapper.selectList(w);
    }

    @Override
    public int deleteByCreateTimeBefore(LocalDateTime time) {
        var w = new MPJLambdaWrapper<UserLoginHistory>().lt(UserLoginHistory::getCreateTime, time);
        return mapper.delete(w);
    }
}