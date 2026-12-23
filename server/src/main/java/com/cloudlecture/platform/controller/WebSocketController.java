package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.config.WebSocketUserRegistry;
import com.cloudlecture.platform.dto.WebSocketMessage;
import com.cloudlecture.platform.mapper.UserMapper;
import com.cloudlecture.platform.service.WebSocketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@RestController
public class WebSocketController {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketController.class);
    
    private final WebSocketService webSocketService;
    private final SimpUserRegistry userRegistry;
    private final UserMapper userMapper;
    private final WebSocketUserRegistry customUserRegistry;

    public WebSocketController(WebSocketService webSocketService, SimpUserRegistry userRegistry,
                              UserMapper userMapper, WebSocketUserRegistry customUserRegistry) {
        this.webSocketService = webSocketService;
        this.userRegistry = userRegistry;
        this.userMapper = userMapper;
        this.customUserRegistry = customUserRegistry;
    }

    @MessageMapping("/chat.send")
    @SendTo("/topic/public")
    public WebSocketMessage sendMessage(WebSocketMessage message, Principal principal) {
        logger.info("用户 {} 发送消息: {}", principal.getName(), message.getType());
        return message;
    }

    @MessageMapping("/notification/read")
    public void markNotificationRead(Map<String, Object> data, @AuthenticationPrincipal Long userId) {
        logger.info("用户 {} 标记通知已读", userId);
    }

    @GetMapping("/ws/online-users")
    public ResponseEntity<?> getOnlineUsers() {
        return ResponseEntity.ok(userRegistry.getUsers());
    }

    @GetMapping("/ws/status")
    public ResponseEntity<?> getWebSocketStatus() {
        Map<String, Object> status = Map.of(
            "enabled", true,
            "endpoint", "/ws",
            "broker", "/topic",
            "userDestination", "/user",
            "onlineUsers", userRegistry.getUsers().size()
        );
        return ResponseEntity.ok(status);
    }

    @PostMapping("/ws/broadcast")
    public ResponseEntity<?> broadcastMessage(@RequestBody WebSocketMessage message) {
        webSocketService.broadcastSystemMessage(message.getTitle(), message.getContent());
        return ResponseEntity.ok(Map.of("message", "广播发送成功"));
    }

    @PostMapping("/ws/notify/user/{userId}")
    public ResponseEntity<?> notifyUser(@PathVariable Long userId, @RequestBody WebSocketMessage message) {
        String username = userMapper.findUsernameById(userId);
        if (username != null) {
            webSocketService.sendToUser(username, "/queue/notifications", message);
            return ResponseEntity.ok(Map.of("message", "通知发送成功"));
        }
        return ResponseEntity.badRequest().body(Map.of("message", "用户不存在"));
    }

    @PostMapping("/ws/notify/username/{username}")
    public ResponseEntity<?> notifyByUsername(@PathVariable String username, @RequestBody WebSocketMessage message) {
        webSocketService.sendToUser(username, "/queue/notifications", message);
        return ResponseEntity.ok(Map.of("message", "通知发送成功", "username", username));
    }

    @GetMapping("/ws/custom-online-users")
    public ResponseEntity<?> getCustomOnlineUsers() {
        return ResponseEntity.ok(customUserRegistry.getAllUsers());
    }
}
