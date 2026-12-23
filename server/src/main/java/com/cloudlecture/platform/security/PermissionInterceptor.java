package com.cloudlecture.platform.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

@Component
public class PermissionInterceptor implements HandlerInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(PermissionInterceptor.class);

    @Autowired
    private JwtUtils jwtUtils;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        String requestURI = request.getRequestURI();
        logger.debug("Processing request: {}", requestURI);

        HandlerMethod handlerMethod = (HandlerMethod) handler;

        RequiresRole requiresRole = handlerMethod.getMethodAnnotation(RequiresRole.class);
        if (requiresRole == null) {
            requiresRole = handlerMethod.getBeanType().getAnnotation(RequiresRole.class);
        }

        String authHeader = request.getHeader("Authorization");
        boolean hasValidToken = false;

        logger.debug("requiresRole: {}", requiresRole != null);

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            logger.debug("Token present, validating...");
            if (jwtUtils.validateToken(token)) {
                hasValidToken = true;
                Long userId = jwtUtils.getUserId(token);
                String username = jwtUtils.getUsername(token);
                String userRole = jwtUtils.getRole(token);
                request.setAttribute("userId", userId);
                request.setAttribute("username", username);
                request.setAttribute("role", userRole);
                logger.debug("Token validated, userId: {}, username: {}, role: {}", userId, username, userRole);
            } else {
                logger.debug("Token validation failed");
            }
        }

        if (requiresRole == null) {
            logger.debug("No @RequiresRole, allowing request");
            return true;
        }

        if (!hasValidToken) {
            logger.debug("No valid token for protected endpoint");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"error\":\"令牌无效或已过期\",\"code\":401}");
            return false;
        }

        String userRole = (String) request.getAttribute("role");
        String[] allowedRoles = requiresRole.value();
        boolean requireAll = requiresRole.requireAll();

        boolean hasPermission;
        if (requireAll) {
            hasPermission = Arrays.stream(allowedRoles)
                    .allMatch(role -> role.equals(userRole));
        } else {
            hasPermission = Arrays.stream(allowedRoles)
                    .anyMatch(role -> role.equals(userRole));
        }

        if (!hasPermission) {
            logger.debug("Permission denied for role: {}, allowed: {}", userRole, Arrays.toString(allowedRoles));
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"error\":\"权限不足\",\"code\":403,\"requiredRoles\":\"" +
                    String.join(",", allowedRoles) + "\"}");
            return false;
        }

        logger.debug("Request allowed");
        return true;
    }
}
