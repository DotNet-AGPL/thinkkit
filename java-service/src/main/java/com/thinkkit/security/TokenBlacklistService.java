package com.thinkkit.security;

import com.thinkkit.sysModule.sysOperation.infrastructure.mapper.UserLoginHistoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Token 黑名单服务
 *
 * <p>基于内存的 Token 黑名单管理，用于强制下线功能：</p>
 * <ul>
 *   <li>项目启动时从数据库加载已登出（logout_time IS NOT NULL）的 Token</li>
 *   <li>强制下线时将 Token 加入黑名单并设置 logout_time</li>
 *   <li>认证时检查 Token 是否在黑名单中</li>
 *   <li>定时清理已过期的黑名单 Token</li>
 * </ul>
 *
 * <p>缓存结构：tokenId -> 过期时间（登录时间 + Token 有效期）</p>
 *
 * <p>黑名单判断逻辑：logout_time IS NOT NULL 表示已被强制下线</p>
 **/
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private final UserLoginHistoryMapper userLoginHistoryMapper;

    @Value("${jwt.expiration:86400000}")
    private long jwtExpirationMs;

    /**
     * 黑名单缓存：tokenId -> 过期时间
     * 使用 ConcurrentHashMap 保证线程安全
     */
    private final Map<String, LocalDateTime> blacklistCache = new ConcurrentHashMap<>();

    /**
     * 项目启动时加载黑名单数据
     */
    @PostConstruct
    public void init() {
        log.info("开始加载 Token 黑名单数据...");
        loadBlacklistFromDatabase();
        log.info("Token 黑名单加载完成，共 {} 条记录", blacklistCache.size());
    }

    /**
     * 从数据库加载黑名单 Token
     * 只加载已登出（包括强制下线）且未过期的 Token
     */
    private void loadBlacklistFromDatabase() {
        try {
            // 计算最早的有效登录时间（当前时间 - Token有效期）
            // 使用秒为单位计算，避免纳秒精度问题
            var jwtExpirationSeconds = jwtExpirationMs / 1000;
            var minLoginTime = LocalDateTime.now().minusSeconds(jwtExpirationSeconds);

            // 查询所有黑名单 Token
            var blacklistedRecords = userLoginHistoryMapper.selectBlacklistedTokens(minLoginTime);

            for (var record : blacklistedRecords) {
                var tokenId = record.getTokenId();
                var loginTime = record.getLoginTime();

                if (tokenId != null && !tokenId.isEmpty() && loginTime != null) {
                    // 计算过期时间：登录时间 + Token有效期
                    var expireTime = loginTime.plusSeconds(jwtExpirationSeconds);
                    blacklistCache.put(tokenId, expireTime);
                }
            }

            log.debug("从数据库加载了 {} 个黑名单 Token", blacklistedRecords.size());
        } catch (Exception e) {
            log.error("加载黑名单数据失败", e);
        }
    }

    /**
     * 将 Token 加入黑名单
     *
     * @param tokenId    Token标识
     * @param loginTime  登录时间（用于计算过期时间）
     */
    public void addToBlacklist(String tokenId, LocalDateTime loginTime) {
        if (tokenId == null || tokenId.isEmpty()) {
            return;
        }

        // 计算过期时间：登录时间 + Token有效期（使用秒为单位）
        var jwtExpirationSeconds = jwtExpirationMs / 1000;
        var expireTime = loginTime.plusSeconds(jwtExpirationSeconds);
        blacklistCache.put(tokenId, expireTime);

        log.info("Token 已加入黑名单: tokenId={}, 过期时间={}", tokenId, expireTime);
    }

    /**
     * 批量将 Token 加入黑名单
     *
     * @param tokenIds   Token标识列表
     * @param loginTime  登录时间
     */
    public void addToBlacklistBatch(Set<String> tokenIds, LocalDateTime loginTime) {
        if (tokenIds == null || tokenIds.isEmpty()) {
            return;
        }

        var jwtExpirationSeconds = jwtExpirationMs / 1000;
        var expireTime = loginTime.plusSeconds(jwtExpirationSeconds);
        for (var tokenId : tokenIds) {
            if (tokenId != null && !tokenId.isEmpty()) {
                blacklistCache.put(tokenId, expireTime);
            }
        }

        log.info("批量加入黑名单: {} 个 Token, 过期时间={}", tokenIds.size(), expireTime);
    }

    /**
     * 检查 Token 是否在黑名单中
     *
     * @param tokenId Token标识
     * @return true-在黑名单中，false-不在黑名单中
     */
    public boolean isBlacklisted(String tokenId) {
        if (tokenId == null || tokenId.isEmpty()) {
            return false;
        }

        var expireTime = blacklistCache.get(tokenId);
        if (expireTime == null) {
            return false;
        }

        // 检查是否已过期（过期后自动移除）
        if (expireTime.isBefore(LocalDateTime.now())) {
            blacklistCache.remove(tokenId);
            return false;
        }

        return true;
    }

    /**
     * 从黑名单中移除 Token
     *
     * @param tokenId Token标识
     */
    public void removeFromBlacklist(String tokenId) {
        if (tokenId != null) {
            blacklistCache.remove(tokenId);
            log.debug("Token 已从黑名单移除: {}", tokenId);
        }
    }

    /**
     * 定时清理过期的黑名单 Token
     * 每 5 分钟执行一次
     */
    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void cleanupExpiredTokens() {
        var now = LocalDateTime.now();
        var removedCount = 0;

        // 遍历并移除过期的 Token
        var iterator = blacklistCache.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            if (entry.getValue().isBefore(now)) {
                iterator.remove();
                removedCount++;
            }
        }

        if (removedCount > 0) {
            log.info("清理过期黑名单 Token: 移除 {} 条, 剩余 {} 条", removedCount, blacklistCache.size());
        }
    }

    /**
     * 获取黑名单大小
     */
    public int getBlacklistSize() {
        return blacklistCache.size();
    }

    /**
     * 清空黑名单（用于测试）
     */
    public void clear() {
        blacklistCache.clear();
        log.info("黑名单已清空");
    }
}
