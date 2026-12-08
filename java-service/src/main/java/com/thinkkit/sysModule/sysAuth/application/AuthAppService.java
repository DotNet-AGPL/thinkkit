package com.thinkkit.sysModule.sysAuth.application;

import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.ResultCode;
import com.thinkkit.exception.BusinessException;
import com.thinkkit.security.JwtTokenProvider;
import com.thinkkit.sysModule.sysAuth.dto.JwtResponse;
import com.thinkkit.sysModule.sysAuth.dto.LoginRequest;
import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistoryRepository;
import com.thinkkit.sysModule.sysOperation.application.UserLoginHistoryAppService;
import com.thinkkit.sysModule.sysUser.domain.User;
import com.thinkkit.sysModule.sysUser.domain.User.Status;
import com.thinkkit.sysModule.sysUser.domain.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 认证服务类
 * 提供用户登录、Token 刷新等认证相关功能
 **/
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthAppService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserLoginHistoryAppService userLoginHistoryAppService;
    private final UserLoginHistoryRepository userLoginHistoryRepository;

    /**
     * 用户登录（仅按用户名查询，与 .NET 一致）
     *
     * 事务边界：登录信息更新与登录历史写入在同一事务内，复用同一数据库连接。
     */
    @Transactional(rollbackFor = Exception.class)
    public JwtResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        var user = userRepository.findByUsername(request.getLoginName());

        var ipAddress = getClientIpAddress(httpRequest);

        if (user == null) {
            throw new BusinessException(2001, "用户不存在");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(2003, "密码错误");
        }

        if (user.getStatus() != Status.ENABLED) {
            throw new BusinessException(2006, "账号已被禁用");
        }

        userRepository.updateLastLoginInfo(user.getId(), LocalDateTime.now(), ipAddress);

        var tokenId = java.util.UUID.randomUUID().toString().replace("-", "");

        var token = jwtTokenProvider.generateToken(user.getCode(), user.getId(), tokenId);

        userLoginHistoryAppService.recordLoginSuccess(user, httpRequest, tokenId);

        log.info("用户登录成功: {}, IP: {}, tokenId: {}", user.getCode(), ipAddress, tokenId);

        var response = new JwtResponse();
        response.setToken(token);
        response.setUserCode(user.getCode());
        response.setUsername(user.getUsername());
        response.setNickname(user.getNickname());
        response.setIsAdmin(user.isAdmin());
        return response;
    }

    /**
     * 刷新 Token
     *
     * @param token 当前有效的 JWT Token
     * @return 新的 JwtResponse
     */
    public JwtResponse refresh(String token) {
        if (StringUtils.isBlank(token) || !jwtTokenProvider.validateToken(token)) {
            throw new BusinessException(ResultCode.TOKEN_EXPIRED);
        }

        var tokenId = jwtTokenProvider.getTokenIdFromToken(token);
        if (tokenId != null) {
            var session = userLoginHistoryRepository.selectActiveSessionByTokenId(tokenId);
            if (session == null) {
                throw new BusinessException(ResultCode.TOKEN_INVALID);
            }
        }

        var userId = jwtTokenProvider.getUserIdFromToken(token);
        var user = userRepository.findById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        if (user.getStatus() != Status.ENABLED) {
            throw new BusinessException(2006, "账号已被禁用");
        }

        var newToken = jwtTokenProvider.generateToken(user.getCode(), userId, tokenId);

        if (tokenId != null) {
            var newExpireTime = LocalDateTime.now().plusHours(24);
            userLoginHistoryRepository.updateTokenExpireTime(tokenId, newExpireTime);
        }

        var response = new JwtResponse()
                .setToken(newToken)
                .setUserCode(user.getCode())
                .setUsername(user.getUsername())
                .setNickname(user.getNickname())
                .setIsAdmin(user.isAdmin());
        log.info("Token 刷新成功: userId={}, tokenId={}", userId, tokenId);
        return response;
    }

    private String getClientIpAddress(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }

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

    private boolean isCodeExists(String code) {
        return userRepository.existsByCode(code);
    }

    private boolean isEmailExists(String email) {
        if (!StringUtils.isNotBlank(email)) {
            return false;
        }
        return userRepository.existsByEmail(email);
    }

    private boolean isPhoneExists(String phone) {
        return userRepository.existsByPhone(phone);
    }
}
