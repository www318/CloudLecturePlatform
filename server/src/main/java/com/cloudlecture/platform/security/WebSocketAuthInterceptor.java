package com.cloudlecture.platform.security;

import com.cloudlecture.platform.config.WebSocketUserRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketAuthInterceptor.class);

    private final JwtUtils jwtUtils;
    private final WebSocketUserRegistry userRegistry;

    public WebSocketAuthInterceptor(JwtUtils jwtUtils, WebSocketUserRegistry userRegistry) {
        this.jwtUtils = jwtUtils;
        this.userRegistry = userRegistry;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String token = extractToken(accessor);
            String sessionId = accessor.getSessionId();

            logger.info("[WebSocket] New connection - sessionId: {}, token present: {}", sessionId, token != null);

            if (token != null && jwtUtils.validateToken(token)) {
                String username = jwtUtils.getUsername(token);
                String role = jwtUtils.getRole(token);

                logger.info("[WebSocket] Token valid - username: {}, role: {}", username, role);

                if (username != null) {
                    accessor.setUser(() -> username);
                    userRegistry.registerUser(username, sessionId);
                    logger.info("[WebSocket] User registered: {} (session: {})", username, sessionId);
                }
            } else {
                logger.warn("[WebSocket] Token invalid or missing - allowing anonymous connection");
            }
        }

        if (accessor != null && StompCommand.DISCONNECT.equals(accessor.getCommand())) {
            String sessionId = accessor.getSessionId();
            if (sessionId != null) {
                userRegistry.unregisterUser(sessionId);
                logger.info("[WebSocket] User disconnected - sessionId: {}", sessionId);
            }
        }

        return message;
    }

    private String extractToken(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }
}
