package com.thinkkit.security;

import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.config.JwtWhitelistProperties;
import com.thinkkit.sysModule.sysOperation.infrastructure.mapper.UserLoginHistoryMapper;
import com.thinkkit.sysModule.sysUser.domain.User;
import com.thinkkit.sysModule.sysUser.infrastructure.mapper.UserMapper;
import com.thinkkit.util.MemoryCacheUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JWT 认证过滤器
 *
 * <p> HTTP 请求进行 JWT 认证，特性：</p>
 * <ul>
 *   <li>从 Authorization 请求头提取 Bearer Token</li>
 *   <li>白名单路径：有 Token 则解析用户信息，无 Token 也继续执行</li>
 *   <li>非白名单路径：必须有有效 Token，否则返回 401</li>
 *   <li>降频更新用户最后访问时间（每分钟最多更新一次）</li>
 * </ul>
 **/
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String HEADER_AUTHORIZATION = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final long ACCESS_TIME_UPDATE_INTERVAL_MS = 60_000L;

    private final JwtTokenProvider jwtTokenProvider;
    private final UserMapper userMapper;
    private final JwtWhitelistProperties whitelistProperties;
    private final TokenBlacklistService tokenBlacklistService;
    private final UserLoginHistoryMapper userLoginHistoryMapper;

    private final ConcurrentHashMap<String, Long> lastUpdateTimeCache = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        var requestPath = request.getServletPath();
        var isWhitelisted = whitelistProperties.isWhitelisted(requestPath);

        var token = resolveToken(request);
        if (StringUtils.isNotBlank(token) && jwtTokenProvider.validateToken(token)) {
            if (isTokenBlacklisted(token)) {
                log.warn("Token 已被拉黑，拒绝访问: {}", jwtTokenProvider.getTokenIdFromToken(token));
                sendUnauthorizedResponse(response, "Token 已失效，请重新登录");
                return;
            }
            authenticateUser(token);
        } else if (!isWhitelisted) {
            log.debug("非白名单路径 [{}] 缺少有效 Token，拒绝访问", requestPath);
            sendUnauthorizedResponse(response, "未授权访问，请先登录");
            return;
        }

        if (SecurityContextHolder.getContext().getAuthentication() == null && !isWhitelisted) {
            sendUnauthorizedResponse(response, "未授权访问，请先登录");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void sendUnauthorizedResponse(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":401,\"message\":\"" + message + "\",\"data\":null}");
    }

    private boolean isTokenBlacklisted(String token) {
        var tokenId = jwtTokenProvider.getTokenIdFromToken(token);
        if (tokenId != null && !tokenId.isEmpty()) {
            return tokenBlacklistService.isBlacklisted(tokenId);
        }
        return false;
    }

    private void authenticateUser(String token) {
        var userCode = jwtTokenProvider.getUsernameFromToken(token);
        var tokenId = jwtTokenProvider.getTokenIdFromToken(token);

        var user = findUser(userCode);
        if (user != null) {
            setAuthentication(user);

            if (tokenId != null && !tokenId.isEmpty()) {
                tryRefreshAccessTime(tokenId);
            }
            log.debug("用户 [{}] 认证成功", userCode);
        }
    }

    private User findUser(String userCode) {
        var clazz = this.getClass();
        var method = "findUser";
        var params = new LinkedHashMap<String, Object>();
        params.put("userCode", userCode);

        var cacheValue = MemoryCacheUtil.GetCache(clazz, method, params);
        if (cacheValue != null && cacheValue.getValue() != null) {
            return (User) cacheValue.getValue();
        }

        var user = userMapper.selectOne(new MPJLambdaWrapper<User>().eq(User::getCode, userCode));

        if (user == null) {
            log.warn("JWT Token 有效，但用户 [{}] 不存在", userCode);

            return user;
        }

        MemoryCacheUtil.SetCache(clazz, method, params, user, 120);

        return user;
    }

    private void setAuthentication(User user) {
        var authentication = new UsernamePasswordAuthenticationToken(user, null, null);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private String resolveToken(HttpServletRequest request) {
        var bearerToken = request.getHeader(HEADER_AUTHORIZATION);
        if (StringUtils.isNotBlank(bearerToken) && bearerToken.startsWith(BEARER_PREFIX)) {
            return bearerToken.substring(BEARER_PREFIX.length());
        }
        return null;
    }

    private void tryRefreshAccessTime(String tokenId) {
        var now = System.currentTimeMillis();
        var lastUpdate = lastUpdateTimeCache.get(tokenId);

        if (lastUpdate == null || now - lastUpdate > ACCESS_TIME_UPDATE_INTERVAL_MS) {
            userLoginHistoryMapper.updateLastAccessTimeByTokenId(tokenId, LocalDateTime.now());
            lastUpdateTimeCache.put(tokenId, now);
            log.trace("更新用户最后访问时间: tokenId={}", tokenId);
        }
    }
}