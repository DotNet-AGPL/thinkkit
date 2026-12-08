package com.thinkkit.sysModule.sysOperation.infrastructure.mapper;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.github.yulichang.base.MPJBaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistory;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户登录历史Mapper接口
 **/
@Mapper
public interface UserLoginHistoryMapper extends MPJBaseMapper<UserLoginHistory> {

    /**
     * 分页查询用户登录历史
     *
     * @param page    分页参数
     * @param userCode  用户ID（可选）
     * @param username 用户名（可选，模糊查询）
     * @param phone   手机号（可选，模糊查询）
     * @param loginStatus 登录状态（可选）
     * @param startTime 开始时间（可选）
     * @param endTime   结束时间（可选）
     * @return 分页结果
     */
    default IPage<UserLoginHistory> selectLoginHistoryPage(
            Page<UserLoginHistory> page,
            String userCode,
            String username,
            String phone,
            UserLoginHistory.LoginStatus loginStatus,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String deviceType) {
        var wrapper = new MPJLambdaWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getDeleted, false);

        if (userCode != null) {
            wrapper.eq(UserLoginHistory::getUserCode, userCode);
        }
        if (StringUtils.isNotBlank(userCode)) {
            wrapper.eq(UserLoginHistory::getUserCode, userCode);
        }
        if (username != null && !username.isEmpty()) {
            wrapper.like(UserLoginHistory::getUsername, username);
        }
        if (phone != null && !phone.isEmpty()) {
            wrapper.like(UserLoginHistory::getPhone, phone);
        }
        if (loginStatus != null) {
            wrapper.eq(UserLoginHistory::getLoginStatus, loginStatus);
        }
        if (startTime != null) {
            wrapper.ge(UserLoginHistory::getLoginTime, startTime);
        }
        if (endTime != null) {
            wrapper.le(UserLoginHistory::getLoginTime, endTime);
        }
        if (StringUtils.isNotBlank(deviceType)) {
            wrapper.eq(UserLoginHistory::getDeviceType, deviceType);
        }

        wrapper.orderByDesc(UserLoginHistory::getLoginTime);
        return selectPage(page, wrapper);
    }

    /**
     * 查询用户的最近登录记录
     *
     * @param userCode 用户ID
     * @param limit  限制条数
     * @return 登录历史列表
     */
    default List<UserLoginHistory> selectRecentByUserCode(String userCode, Integer limit) {
        var wrapper = new MPJLambdaWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getUserCode, userCode)
                .eq(UserLoginHistory::getDeleted, false)
                .orderByDesc(UserLoginHistory::getLoginTime);

        if (limit != null) {
            return this.selectPage(new Page<>(1, limit, false), wrapper).getRecords();
        }

        return selectList(wrapper);
    }

    /**
     * 查询用户最后一次登录记录
     *
     * @param userCode 用户ID
     * @return 登录历史记录
     */
    default UserLoginHistory selectLastLoginByUserCode(String userCode) {
        var wrapper = new MPJLambdaWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getUserCode, userCode)
                .eq(UserLoginHistory::getDeleted, false)
                .eq(UserLoginHistory::getLoginStatus, UserLoginHistory.LoginStatus.SUCCESS)
                .orderByDesc(UserLoginHistory::getLoginTime);

        return selectPage(new Page<>(1,1), wrapper).getRecords().stream().findFirst().orElse(null);
    }

    /**
     * 统计用户登录次数
     *
     * @param userCode      用户ID
     * @param loginStatus 登录状态（可选）
     * @return 登录次数
     */
    default Long countLoginByUserCode(String userCode, UserLoginHistory.LoginStatus loginStatus) {
        var wrapper = new MPJLambdaWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getUserCode, userCode)
                .eq(UserLoginHistory::getDeleted, false);

        if (loginStatus != null) {
            wrapper.eq(UserLoginHistory::getLoginStatus, loginStatus);
        }

        return selectCount(wrapper);
    }

    /**
     * 统计指定时间范围内的登录次数
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @param loginStatus 登录状态（可选）
     * @return 登录次数
     */
    default Long countLoginByTimeRange(LocalDateTime startTime, LocalDateTime endTime, UserLoginHistory.LoginStatus loginStatus) {
        var wrapper = new MPJLambdaWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getDeleted, false)
                .ge(UserLoginHistory::getLoginTime, startTime)
                .le(UserLoginHistory::getLoginTime, endTime);

        if (loginStatus != null) {
            wrapper.eq(UserLoginHistory::getLoginStatus, loginStatus);
        }

        return selectCount(wrapper);
    }

    /**
     * 更新登出时间
     *
     * @param id         记录ID
     * @param logoutTime 登出时间
     * @return 影响行数
     */
    default int updateLogoutTime(Long id, LocalDateTime logoutTime) {
        return update(null, new LambdaUpdateWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getId, id)
                .set(UserLoginHistory::getLogoutTime, logoutTime)
                .set(UserLoginHistory::getUpdateTime, LocalDateTime.now()));
    }

    /**
     * 根据Token ID更新登出时间
     *
     * @param tokenId    Token标识
     * @param logoutTime 登出时间
     * @return 影响行数
     */
    default int updateLogoutTimeByTokenId(String tokenId, LocalDateTime logoutTime) {
        return Math.toIntExact(update(null, new LambdaUpdateWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getTokenId, tokenId)
                .isNull(UserLoginHistory::getLogoutTime)
                .set(UserLoginHistory::getLogoutTime, logoutTime)
                .set(UserLoginHistory::getUpdateTime, LocalDateTime.now())));
    }

    /**
     * 查询用户的所有活跃登录会话（未登出）
     *
     * @param userCode 用户ID
     * @return 登录历史列表
     */
    default List<UserLoginHistory> selectActiveSessions(String userCode) {
        return selectList(new MPJLambdaWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getUserCode, userCode)
                .eq(UserLoginHistory::getLoginStatus, UserLoginHistory.LoginStatus.SUCCESS)
                .isNull(UserLoginHistory::getLogoutTime)
                .eq(UserLoginHistory::getDeleted, false)
                .orderByDesc(UserLoginHistory::getLoginTime));
    }

    /**
     * 通过 tokenId 查询当前活跃会话
     *
     * @param tokenId Token标识
     * @return 登录历史记录
     */
    default UserLoginHistory selectActiveSessionByTokenId(String tokenId) {
        return selectOne(new MPJLambdaWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getTokenId, tokenId)
                .eq(UserLoginHistory::getLoginStatus, UserLoginHistory.LoginStatus.SUCCESS)
                .isNull(UserLoginHistory::getLogoutTime));
    }

    /**
     * 批量插入登录历史记录
     *
     * @param histories 登录历史列表
     * @return 影响行数
     */
    default int batchInsert(List<UserLoginHistory> histories) {
        if (histories == null || histories.isEmpty()) {
            return 0;
        }
        var count = 0;
        for (var history : histories) {
            insert(history);
            count++;
        }
        return count;
    }

    /**
     * 根据关键词搜索用户名（模糊查询）
     *
     * @param keyword 搜索关键词
     * @return 用户名列表
     */
    default List<String> selectUsernameSuggestions(String keyword, Long limit) {
        var wrapper = new MPJLambdaWrapper<UserLoginHistory>()
                .selectAs(UserLoginHistory::getUsername, "username")
                .eq(UserLoginHistory::getDeleted, false)
                .like(UserLoginHistory::getUsername, keyword)
                .orderByAsc(UserLoginHistory::getUsername);

        return selectMapsPage(new Page<>(1, limit, false), wrapper).getRecords().stream()
                .map(m-> MapUtils.getString(m, "username"))
                .collect(Collectors.toList());
    }

    // ==================== 在线用户相关方法 ====================

    /**
     * 分页查询在线用户
     * 在线条件：logout_time IS NULL AND token_expire_time > NOW()
     *
     * @param page       分页参数
     * @param username   用户名（可选，模糊查询）
     * @param phone      手机号（可选，模糊查询）
     * @param deviceType 设备类型（可选）
     * @return 分页结果（每个会话一条记录）
     */
    default IPage<UserLoginHistory> selectOnlineUsersPage(
            Page<UserLoginHistory> page,
            String username,
            String phone,
            String deviceType) {
        var wrapper = new MPJLambdaWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getDeleted, false)
                .eq(UserLoginHistory::getLoginStatus, UserLoginHistory.LoginStatus.SUCCESS)
                .isNull(UserLoginHistory::getLogoutTime)
                .gt(UserLoginHistory::getTokenExpireTime, LocalDateTime.now())
                .isNotNull(UserLoginHistory::getTokenId);

        if (StringUtils.isNotBlank(username)) {
            wrapper.like(UserLoginHistory::getUsername, username);
        }
        if (StringUtils.isNotBlank(phone)) {
            wrapper.like(UserLoginHistory::getPhone, phone);
        }
        if (StringUtils.isNotBlank(deviceType)) {
            wrapper.eq(UserLoginHistory::getDeviceType, deviceType);
        }

        wrapper.orderByDesc(UserLoginHistory::getLoginTime);
        return selectPage(page, wrapper);
    }

    /**
     * 统计在线会话总数
     *
     * @return 在线会话总数
     */
    default Long countOnlineSessions() {
        var wrapper = new MPJLambdaWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getDeleted, false)
                .eq(UserLoginHistory::getLoginStatus, UserLoginHistory.LoginStatus.SUCCESS)
                .isNull(UserLoginHistory::getLogoutTime)
                .gt(UserLoginHistory::getTokenExpireTime, LocalDateTime.now())
                .isNotNull(UserLoginHistory::getTokenId);
        return selectCount(wrapper);
    }

    /**
     * 统计在线用户总数（去重）
     *
     * @return 在线用户总数
     */
    default Long countOnlineUsers() {
        var wrapper = new MPJLambdaWrapper<UserLoginHistory>()
                .select(UserLoginHistory::getUserCode).distinct()
                .eq(UserLoginHistory::getDeleted, false)
                .eq(UserLoginHistory::getLoginStatus, UserLoginHistory.LoginStatus.SUCCESS)
                .isNull(UserLoginHistory::getLogoutTime)
                .gt(UserLoginHistory::getTokenExpireTime, LocalDateTime.now())
                .isNotNull(UserLoginHistory::getTokenId);
        return selectCount(wrapper);
    }

    /**
     * 按设备类型统计在线会话数
     *
     * @return 设备类型 -> 会话数
     */
    default java.util.Map<String, Long> countOnlineByDeviceType() {
        var records = selectMaps(new MPJLambdaWrapper<UserLoginHistory>()
                .selectAs(UserLoginHistory::getDeviceType, "device_type")
                .selectCount(UserLoginHistory::getId, "count")
                .eq(UserLoginHistory::getDeleted, false)
                .eq(UserLoginHistory::getLoginStatus, UserLoginHistory.LoginStatus.SUCCESS)
                .isNull(UserLoginHistory::getLogoutTime)
                .gt(UserLoginHistory::getTokenExpireTime, LocalDateTime.now())
                .isNotNull(UserLoginHistory::getTokenId)
                .groupBy(UserLoginHistory::getDeviceType));

        return records.stream()
                .collect(Collectors.toMap(
                        m -> MapUtils.getString(m, "device_type", "UNKNOWN"),
                        m -> MapUtils.getLong(m, "count", 0L)
                ));
    }

    /**
     * 统计指定用户的在线会话数
     *
     * @param userCode 用户ID
     * @return 在线会话数
     */
    default Integer countUserOnlineSessions(String userCode) {
        var wrapper = new MPJLambdaWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getUserCode, userCode)
                .eq(UserLoginHistory::getDeleted, false)
                .eq(UserLoginHistory::getLoginStatus, UserLoginHistory.LoginStatus.SUCCESS)
                .isNull(UserLoginHistory::getLogoutTime)
                .gt(UserLoginHistory::getTokenExpireTime, LocalDateTime.now())
                .isNotNull(UserLoginHistory::getTokenId);
        return Math.toIntExact(selectCount(wrapper));
    }

    /**
     * 更新指定会话的最后访问时间
     *
     * @param tokenId       Token标识
     * @param lastAccessTime 最后访问时间
     * @return 影响行数
     */
    default int updateLastAccessTimeByTokenId(String tokenId, LocalDateTime lastAccessTime) {
        return update(null, new LambdaUpdateWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getTokenId, tokenId)
                .isNull(UserLoginHistory::getLogoutTime)
                .set(UserLoginHistory::getLastAccessTime, lastAccessTime)
                .set(UserLoginHistory::getUpdateTime, LocalDateTime.now()));
    }

    /**
     * 更新 Token 过期时间（续期时使用）
     *
     * @param tokenId       Token标识
     * @param tokenExpireTime 新的过期时间
     * @return 影响行数
     */
    default int updateTokenExpireTime(String tokenId, LocalDateTime tokenExpireTime) {
        return update(null, new LambdaUpdateWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getTokenId, tokenId)
                .isNull(UserLoginHistory::getLogoutTime)
                .set(UserLoginHistory::getTokenExpireTime, tokenExpireTime)
                .set(UserLoginHistory::getUpdateTime, LocalDateTime.now()));
    }

    default int updateLogoutTimeByUserCode(String userCode, LocalDateTime logoutTime) {
        return Math.toIntExact(update(null, new LambdaUpdateWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getUserCode, userCode)
                .eq(UserLoginHistory::getDeleted, false)
                .eq(UserLoginHistory::getLoginStatus, UserLoginHistory.LoginStatus.SUCCESS)
                .isNull(UserLoginHistory::getLogoutTime)
                .set(UserLoginHistory::getLogoutTime, logoutTime)
                .set(UserLoginHistory::getUpdateTime, LocalDateTime.now())));
    }

    /**
     * 根据登录历史记录ID批量更新登出时间
     *
     * @param ids        登录历史记录ID列表
     * @param logoutTime 登出时间
     * @return 影响行数
     */
    default int batchUpdateLogoutTime(List<Long> ids, LocalDateTime logoutTime) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        return update(null, new LambdaUpdateWrapper<UserLoginHistory>()
                .in(UserLoginHistory::getId, ids)
                .eq(UserLoginHistory::getDeleted, false)
                .isNull(UserLoginHistory::getLogoutTime)
                .set(UserLoginHistory::getLogoutTime, logoutTime)
                .set(UserLoginHistory::getUpdateTime, LocalDateTime.now()));
    }

    // ==================== Token 黑名单相关方法 ====================

    /**
     * 查询已登出（被强制下线）且未过期的 Token 信息
     * 条件：logout_time IS NOT NULL 且 login_time > minLoginTime（Token 仍在有效期内）
     *
     * @param minLoginTime 最早登录时间（当前时间 - Token有效期）
     * @return 登录历史列表（包含 token_id 和 login_time）
     */
    default List<UserLoginHistory> selectBlacklistedTokens(LocalDateTime minLoginTime) {
        return selectList(new MPJLambdaWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getDeleted, false)
                .isNotNull(UserLoginHistory::getLogoutTime)
                .isNotNull(UserLoginHistory::getTokenId)
                .ne(UserLoginHistory::getTokenId, "")
                .gt(UserLoginHistory::getLoginTime, minLoginTime));
    }

    /**
     * 根据登录历史记录ID设置登出时间（强制下线）
     *
     * @param id 记录ID
     * @return 影响行数
     */
    default int updateBlacklistById(Long id) {
        return update(null, new LambdaUpdateWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getId, id)
                .eq(UserLoginHistory::getDeleted, false)
                .set(UserLoginHistory::getLogoutTime, LocalDateTime.now())
                .set(UserLoginHistory::getUpdateTime, LocalDateTime.now()));
    }

    /**
     * 批量设置用户所有在线会话为登出状态（强制下线）
     *
     * @param userCode 用户ID
     * @return 影响行数
     */
    default int updateBlacklistByUserCode(String userCode) {
        var minLoginTime = LocalDateTime.now().minusHours(24);
        return update(null, new LambdaUpdateWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getUserCode, userCode)
                .eq(UserLoginHistory::getDeleted, false)
                .eq(UserLoginHistory::getLoginStatus, UserLoginHistory.LoginStatus.SUCCESS)
                .isNull(UserLoginHistory::getLogoutTime)
                .gt(UserLoginHistory::getLoginTime, minLoginTime)
                .set(UserLoginHistory::getLogoutTime, LocalDateTime.now())
                .set(UserLoginHistory::getUpdateTime, LocalDateTime.now()));
    }

    /**
     * 根据登录历史记录ID查询 Token 信息
     *
     * @param id 记录ID
     * @return 登录历史记录（只包含 id, token_id, login_time）
     */
    default UserLoginHistory selectTokenInfoById(Long id) {
        return selectOne(new MPJLambdaWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getId, id)
                .eq(UserLoginHistory::getDeleted, false)
                .select(UserLoginHistory::getId, UserLoginHistory::getTokenId, 
                        UserLoginHistory::getLoginTime, UserLoginHistory::getUserCode, 
                        UserLoginHistory::getUsername));
    }

    /**
     * 根据 Token ID 查询登录记录
     *
     * @param tokenId Token标识
     * @return 登录历史记录
     */
    default UserLoginHistory selectTokenInfoByTokenId(String tokenId) {
        var minLoginTime = LocalDateTime.now().minusHours(24);

        var wrapper = new MPJLambdaWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getTokenId, tokenId)
                .eq(UserLoginHistory::getDeleted, false)
                .eq(UserLoginHistory::getLoginStatus, UserLoginHistory.LoginStatus.SUCCESS)
                .gt(UserLoginHistory::getLoginTime, minLoginTime);

        return selectPage(new Page<>(1,1), wrapper).getRecords().stream().findFirst().orElse(null);
    }

    /**
     * 查询用户所有在线会话的 Token 信息
     *
     * @param userCode 用户ID
     * @return 登录历史列表（只包含 id, token_id, login_time）
     */
    default List<UserLoginHistory> selectOnlineTokenInfosByUserCode(String userCode) {
        var minLoginTime = LocalDateTime.now().minusHours(24);
        return selectList(new MPJLambdaWrapper<UserLoginHistory>()
                .eq(UserLoginHistory::getUserCode, userCode)
                .eq(UserLoginHistory::getDeleted, false)
                .eq(UserLoginHistory::getLoginStatus, UserLoginHistory.LoginStatus.SUCCESS)
                .isNull(UserLoginHistory::getLogoutTime)
                .isNotNull(UserLoginHistory::getTokenId)
                .ne(UserLoginHistory::getTokenId, "")
                .gt(UserLoginHistory::getLoginTime, minLoginTime)
                .orderByDesc(UserLoginHistory::getLoginTime));
    }
}

