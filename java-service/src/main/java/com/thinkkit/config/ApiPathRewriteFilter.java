package com.thinkkit.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiPathRewriteFilter extends OncePerRequestFilter {

    private static final String API_PREFIX = "/api";

    private static final Set<String> EXCLUDED_PATHS = Set.of("/api/files/", "/api/static/");

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        var requestPath = request.getServletPath();

        if (requestPath.equals(API_PREFIX) || requestPath.startsWith(API_PREFIX + "/")) {
            if (EXCLUDED_PATHS.stream().anyMatch(requestPath::startsWith)) {
                filterChain.doFilter(request, response);
                return;
            }

            final var rewrittenPath = requestPath.length() == API_PREFIX.length()
                    ? "/" : requestPath.substring(API_PREFIX.length());

            var wrapped = new HttpServletRequestWrapper(request) {
                @Override
                public String getRequestURI() {
                    return request.getContextPath() + rewrittenPath;
                }

                @Override
                public String getServletPath() {
                    return rewrittenPath;
                }
            };

            filterChain.doFilter(wrapped, response);
            return;
        }

        filterChain.doFilter(request, response);
    }
}
