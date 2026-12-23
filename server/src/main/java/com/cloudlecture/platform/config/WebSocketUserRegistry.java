package com.cloudlecture.platform.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component
public class WebSocketUserRegistry {
    
    private static final Logger logger = LoggerFactory.getLogger(WebSocketUserRegistry.class);

    private final Map<String, String> userSessions = new ConcurrentHashMap<>();
    private final Map<String, Long> sessionConnectTime = new ConcurrentHashMap<>();

    public void registerUser(String username, String sessionId) {
        userSessions.put(sessionId, username);
        sessionConnectTime.put(sessionId, System.currentTimeMillis());
        logger.info("[WebSocketRegistry] User registered: {} (session: {}, total online: {})", 
            username, sessionId, userSessions.size());
    }

    public void unregisterUser(String sessionId) {
        String username = userSessions.remove(sessionId);
        sessionConnectTime.remove(sessionId);
        logger.info("[WebSocketRegistry] User unregistered: {} (session: {}, total online: {})", 
            username, sessionId, userSessions.size());
    }

    public boolean isUserOnline(String username) {
        return userSessions.containsValue(username);
    }

    public Set<String> getOnlineUsers() {
        return userSessions.values().stream().collect(Collectors.toSet());
    }

    public Map<String, String> getAllUsers() {
        return new ConcurrentHashMap<>(userSessions);
    }

    public int getOnlineCount() {
        return userSessions.size();
    }
}
