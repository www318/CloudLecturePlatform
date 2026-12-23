package com.cloudlecture.platform.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtUtils jwtUtils;

    private static final List<Pattern> PERMIT_ALL_PATTERNS = List.of(
        Pattern.compile("^/api/auth/(login|register)$"),
        Pattern.compile("^/api/courses/published$"),
        Pattern.compile("^/api/courses/\\d+$"),
        Pattern.compile("^/api/courses/\\d+/stats$"),
        Pattern.compile("^/api/homework/\\d+$"),
        Pattern.compile("^/api/homework/course/\\d+$"),
        Pattern.compile("^/api/announcements/\\d+$"),
        Pattern.compile("^/api/announcements/courses/\\d+$"),
        Pattern.compile("^/api/stats/overview$"),
        Pattern.compile("^/api/stats/courses/popular$"),
        Pattern.compile("^/api/stats/subjects$"),
        Pattern.compile("^/api/stats/platform$"),
        Pattern.compile("^/api/stats/charts/overall$"),
        Pattern.compile("^/api/categories$"),
        Pattern.compile("^/api/categories/\\d+$"),
        Pattern.compile("^/api/files/download/.*$"),
        Pattern.compile("^/api/ws/status$"),
        Pattern.compile("^/api/convert/.*$"),
        Pattern.compile("^/ws(/.*)?$")
    );

    public JwtAuthenticationFilter(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String requestPath = request.getRequestURI();

        logger.debug("Processing request: {} {}", request.getMethod(), requestPath);

        boolean isPermitted = PERMIT_ALL_PATTERNS.stream()
                .anyMatch(pattern -> pattern.matcher(requestPath).matches());

        logger.debug("Path {} permitted: {}", requestPath, isPermitted);

        if (isPermitted) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = getTokenFromRequest(request);

        if (StringUtils.hasText(token) && jwtUtils.validateToken(token)) {
            Long userId = jwtUtils.getUserId(token);
            String username = jwtUtils.getUsername(token);
            String role = jwtUtils.getRole(token);

            logger.info("Setting authentication for user: {}, role: {}, userId: {}", username, role, userId);

            // 设置到 request 属性，供 @RequestAttribute 使用
            request.setAttribute("userId", userId);
            request.setAttribute("username", username);
            request.setAttribute("role", role);

            logger.info("Request attributes set - userId: {}, username: {}, role: {}", userId, username, role);

            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    userId,
                    null,
                    Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
            );

            SecurityContextHolder.getContext().setAuthentication(authentication);

            logger.info("Authentication set: {}", SecurityContextHolder.getContext().getAuthentication());
        } else {
            // 如果 SecurityContext 中已有认证信息，但 request 属性中没有 userId，则从 SecurityContext 获取
            var authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof Long) {
                Long existingUserId = (Long) authentication.getPrincipal();
                request.setAttribute("userId", existingUserId);
                logger.debug("Set userId from SecurityContext: {}", existingUserId);
            } else {
                logger.debug("No valid token for path: {}", requestPath);
            }
        }

        filterChain.doFilter(request, response);
    }

    private String getTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        // Also check query parameter for token (for direct file downloads)
        String queryToken = request.getParameter("token");
        if (StringUtils.hasText(queryToken)) {
            return queryToken;
        }
        return null;
    }
}
