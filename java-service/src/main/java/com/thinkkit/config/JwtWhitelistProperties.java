package com.thinkkit.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * JWT 白名单配置属性类
 * 
 * <p>用于配置不需要 JWT 认证即可访问的路径列表。</p>
 * 
 * <p>配置示例（application.yml）：</p>
 * <pre>
 * jwt:
 *   whitelist:
 *     - /api/public/**
 *     - /api/health
 *     - /swagger-ui/**
 * </pre>
 **/
@Data
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtWhitelistProperties {

    /**
     * 白名单路径列表
     * 
     * <p>支持 Ant 风格的路径模式：</p>
     * <ul>
     *   <li>? 匹配单个字符</li>
     *   <li>* 匹配零个或多个字符（不包括路径分隔符）</li>
     *   <li>** 匹配零个或多个目录</li>
     * </ul>
     */
    private List<String> whitelist = new ArrayList<>();

    /**
     * 检查给定路径是否在白名单中
     *
     * @param requestPath 请求路径
     * @return 如果在白名单中返回 true，否则返回 false
     */
    public boolean isWhitelisted(String requestPath) {
        if (whitelist == null || whitelist.isEmpty()) {
            return false;
        }
        return whitelist.stream()
                .anyMatch(pattern -> matchPath(pattern, requestPath));
    }

    /**
     * 使用 Ant 风格的路径匹配
     *
     * @param pattern 路径模式
     * @param path    实际路径
     * @return 是否匹配
     */
    private boolean matchPath(String pattern, String path) {
        // 标准化路径：移除末尾的多个斜杠，但保留根路径 /
        var normalizedPattern = normalizePath(pattern);
        var normalizedPath = normalizePath(path);

        // 精确匹配
        if (normalizedPattern.equals(normalizedPath)) {
            return true;
        }

        // ** 匹配任意路径 - 要求 /pattern/** 匹配 /pattern 及其子路径
        if (normalizedPattern.endsWith("/**")) {
            var prefix = normalizedPattern.substring(0, normalizedPattern.length() - 3);
            // /api/** 应该匹配 /api 以及 /api/v1, /api/v1/users 等
            return normalizedPath.equals(prefix) || normalizedPath.startsWith(prefix + "/");
        }

        // * 匹配单个路径段
        if (normalizedPattern.contains("*")) {
            return matchWithWildcard(normalizedPattern, normalizedPath);
        }

        return false;
    }

    /**
     * 标准化路径，移除末尾的斜杠（根路径除外）
     *
     * @param path 原始路径
     * @return 标准化后的路径
     */
    private String normalizePath(String path) {
        if (path == null || path.isEmpty()) {
            return "/";
        }
        // 移除末尾的所有斜杠，但保留根路径 /
        var endIndex = path.length();
        while (endIndex > 1 && path.charAt(endIndex - 1) == '/') {
            endIndex--;
        }
        return path.substring(0, endIndex);
    }

    /**
     * 使用通配符进行路径匹配
     *
     * @param pattern 带通配符的模式
     * @param path    实际路径
     * @return 是否匹配
     */
    private boolean matchWithWildcard(String pattern, String path) {
        var patternParts = pattern.split("/");
        var pathParts = path.split("/");

        if (patternParts.length != pathParts.length) {
            return false;
        }

        for (var i = 0; i < patternParts.length; i++) {
            var patternPart = patternParts[i];
            var pathPart = pathParts[i];

            if (patternPart.equals("**")) {
                return true;
            }

            if (patternPart.equals("*")) {
                continue;
            }

            if (patternPart.contains("*")) {
                // 处理类似 "api*" 或 "*api" 的情况
                var regex = patternPart.replace("*", ".*");
                if (!pathPart.matches(regex)) {
                    return false;
                }
            } else if (!patternPart.equals(pathPart)) {
                return false;
            }
        }

        return true;
    }
}
