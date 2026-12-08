package com.thinkkit.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JwtWhitelistProperties 单元测试
 **/
@DisplayName("JWT 白名单配置测试")
class JwtWhitelistPropertiesTest {

    private JwtWhitelistProperties properties;

    @BeforeEach
    void setUp() {
        properties = new JwtWhitelistProperties();
    }

    @Test
    @DisplayName("空白名单列表应该返回 false")
    void isWhitelisted_WithEmptyList_ShouldReturnFalse() {
        // Given
        properties.setWhitelist(Collections.emptyList());

        // When & Then
        assertFalse(properties.isWhitelisted("/any/path"));
    }

    @Test
    @DisplayName("空白名单列表应该返回 false")
    void isWhitelisted_WithNullList_ShouldReturnFalse() {
        // Given
        properties.setWhitelist(null);

        // When & Then
        assertFalse(properties.isWhitelisted("/any/path"));
    }

    @ParameterizedTest
    @CsvSource({
            "/auth/login, /auth/login, true",
            "/auth/register, /auth/login, false",
            "/auth/user/info, /auth/**, true",
            "/auth/login, /auth/**, true",
            "/public/health, /public/**, true",
            "/public/api/v1/users, /public/**, true",
            "/error, /error, true",
            "/error/detail, /error, false",
            "/swagger-ui/index.html, /swagger-ui/**, true",
            "/v3/api-docs, /v3/api-docs/**, true"
    })
    @DisplayName("路径匹配测试")
    void isWhitelisted_VariousPaths_ShouldMatchCorrectly(String requestPath, String pattern, boolean expected) {
        // Given
        properties.setWhitelist(Collections.singletonList(pattern));

        // When
        boolean result = properties.isWhitelisted(requestPath);

        // Then
        assertEquals(expected, result, 
                String.format("路径 '%s' 对模式 '%s' 应该返回 %b", requestPath, pattern, expected));
    }

    @Test
    @DisplayName("多个白名单模式测试")
    void isWhitelisted_WithMultiplePatterns_ShouldMatchAny() {
        // Given
        var whitelist = Arrays.asList(
                "/auth/**",
                "/public/**",
                "/error",
                "/health"
        );
        properties.setWhitelist(whitelist);

        // When & Then
        assertTrue(properties.isWhitelisted("/auth/login"));
        assertTrue(properties.isWhitelisted("/auth/register"));
        assertTrue(properties.isWhitelisted("/public/info"));
        assertTrue(properties.isWhitelisted("/error"));
        assertTrue(properties.isWhitelisted("/health"));
        assertFalse(properties.isWhitelisted("/api/users"));
        assertFalse(properties.isWhitelisted("/admin/dashboard"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/auth/login",
            "/auth/login/",
            "/auth/login//"
    })
    @DisplayName("路径末尾斜杠处理测试")
    void isWhitelisted_TrailingSlash_ShouldBeHandled(String path) {
        // Given
        properties.setWhitelist(Collections.singletonList("/auth/login"));

        // When
        boolean result = properties.isWhitelisted(path);

        // Then
        assertTrue(result, "路径末尾斜杠应该被正确处理");
    }

    @Test
    @DisplayName("精确匹配和通配符混合测试")
    void isWhitelisted_MixedPatterns_ShouldWorkCorrectly() {
        // Given
        var whitelist = Arrays.asList(
                "/auth/login",           // 精确匹配
                "/auth/**",              // 通配符匹配
                "/public/health",        // 精确匹配
                "/swagger-ui/**"         // 通配符匹配
        );
        properties.setWhitelist(whitelist);

        // When & Then
        assertTrue(properties.isWhitelisted("/auth/login"));     // 精确匹配
        assertTrue(properties.isWhitelisted("/auth/register"));  // ** 通配符
        assertTrue(properties.isWhitelisted("/public/health"));  // 精确匹配
        assertFalse(properties.isWhitelisted("/public/info"));   // 不匹配
        assertTrue(properties.isWhitelisted("/swagger-ui/index.html")); // ** 通配符
    }

    @Test
    @DisplayName("嵌套路径通配符测试")
    void isWhitelisted_NestedPaths_ShouldMatch() {
        // Given
        properties.setWhitelist(Collections.singletonList("/api/**"));

        // When & Then
        // /api/** 匹配 /api 本身以及所有子路径
        assertTrue(properties.isWhitelisted("/api"));
        assertTrue(properties.isWhitelisted("/api/v1/users"));
        assertTrue(properties.isWhitelisted("/api/v1/users/123"));
        assertTrue(properties.isWhitelisted("/api/deep/nested/path"));
        assertFalse(properties.isWhitelisted("/apiv1"));
        assertFalse(properties.isWhitelisted("/api-extra"));
    }
}
