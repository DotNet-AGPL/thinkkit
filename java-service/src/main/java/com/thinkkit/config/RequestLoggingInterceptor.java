package com.thinkkit.config;

import com.thinkkit.sysModule.sysUser.domain.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

@Component
public class RequestLoggingInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingInterceptor.class);

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        var uri = request.getRequestURI();
        var queryString = request.getQueryString();
        
        if (queryString != null && !queryString.isEmpty()) {
            uri = uri + "?" + queryString;
        }
        
        var username = getCurrentUsername();
        log.info("[{}] {} - {}", username, request.getMethod(), uri);
        return true;
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) {
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        var status = response.getStatus();
        var uri = request.getRequestURI();
        var username = getCurrentUsername();
        
        if (ex != null) {
            log.error("[{}] 异常: [{}] {} - {}", username, status, uri, ex.getMessage());
        } else if (status >= 400) {
            log.warn("[{}] 响应: [{}] {}", username, status, uri);
        } else {
            log.info("[{}] 响应: [{}] {}", username, status, uri);
        }
    }
    
    private String getCurrentUsername() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof User user) {
            return user.getId() + "_" + user.getUsername() + "_isAdmin=" + user.isAdmin();
        }
        return "匿名用户";
    }
}