package com.thinkkit.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class AppConfigInjectFilter extends OncePerRequestFilter {

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        var path = request.getServletPath();
        return !(path.startsWith("/static/") || path.equals("/static"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        var path = request.getServletPath();
        if ("GET".equalsIgnoreCase(request.getMethod())
                && (path.equals("/static") || path.equals("/static/"))) {
            // 与 .NET 对齐：目录请求直接返回注入后的入口页（200，不跳转）
            var index = java.nio.file.Path.of(System.getProperty("user.dir"), "wwwroot", "static", "index.html");
            if (java.nio.file.Files.exists(index)) {
                var html = java.nio.file.Files.readString(index, StandardCharsets.UTF_8)
                        .replace("<head>", "<head>" + buildBaseTag())
                        .replace("</head>", "<script>window.__APP_CONFIG__=" + buildConfigJson() + "</script></head>");
                response.setContentType("text/html; charset=UTF-8");
                response.getWriter().write(html);
                return;
            }
        }

        var wrapper = new ContentCachingResponseWrapper(response);
        chain.doFilter(request, wrapper);

        if (isHtmlResponse(wrapper)) {
            var configJson = buildConfigJson();
            var script = "<script>window.__APP_CONFIG__=" + configJson + "</script>";
            var baseTag = buildBaseTag();

            var html = new String(wrapper.getContentAsByteArray(), StandardCharsets.UTF_8)
                    .replace("<head>", "<head>" + baseTag)
                    .replace("</head>", script + "</head>");

            response.getOutputStream().write(html.getBytes(StandardCharsets.UTF_8));
        } else {
            wrapper.copyBodyToResponse();
        }
    }

    private boolean isHtmlResponse(ContentCachingResponseWrapper response) {
        var contentType = response.getContentType();
        return contentType != null && contentType.contains("text/html");
    }

    private String getPrefix() {
        return (contextPath == null || contextPath.isEmpty() || contextPath.equals("/"))
                ? "" : contextPath;
    }

    private String buildBaseTag() {
        var prefix = getPrefix();
        return "<base href=\"" + (prefix.isEmpty() ? "/static/" : prefix + "/static/") + "\">";
    }

    private String buildConfigJson() {
        var prefix = getPrefix();
        return String.format(
                "{\"pathBase\":\"%s\",\"apiBase\":\"%s\",\"appBase\":\"%s\"}",
                prefix.isEmpty() ? "/" : prefix + "/",
                prefix + "/api",
                prefix + "/static/");
    }
}
