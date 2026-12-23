package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.config.CurrentUser;
import com.cloudlecture.platform.entity.Message;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.MessageService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/messages")
public class MessageController {

    @Autowired
    private MessageService messageService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getMessages(
            @CurrentUser Long userId,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "isRead", required = false) Boolean isRead,
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "limit", required = false) Integer limit) {
        System.out.println("=== getMessages called ===");
        System.out.println("userId: " + userId);
        System.out.println("isRead: " + isRead + ", limit: " + limit);
        
        if (userId == null) {
            throw new RuntimeException("用户未登录或会话已过期");
        }
        
        List<Message> result;
        if (isRead != null) {
            result = isRead ? messageService.getMessagesByUserId(userId).stream()
                    .filter(Message::getIsRead).toList()
                    : messageService.getUnreadMessagesByUserId(userId);
        } else {
            result = messageService.getMessagesByUserId(userId);
        }

        if (type != null) {
            result = result.stream().filter(m -> type.equals(m.getType())).toList();
        }
        if (q != null) {
            result = result.stream().filter(m ->
                m.getTitle().contains(q) || m.getContent().contains(q)
            ).toList();
        }
        int total = result.size();
        if (limit != null && limit > 0 && result.size() > limit) {
            result = result.subList(0, limit);
        }

        // 转换消息列表，包含 data 字段
        List<Map<String, Object>> messageList = new ArrayList<>();
        for (Message msg : result) {
            Map<String, Object> msgMap = new HashMap<>();
            msgMap.put("id", msg.getId());
            msgMap.put("userId", msg.getUserId());
            msgMap.put("title", msg.getTitle());
            msgMap.put("content", msg.getContent());
            msgMap.put("type", msg.getType());
            msgMap.put("isRead", msg.getIsRead());
            msgMap.put("createdAt", msg.getCreatedAt().toString());
            // 添加 data 字段（如果存在）
            if (msg.getData() != null && !msg.getData().isEmpty()) {
                try {
                    Map<String, Object> dataMap = objectMapper.readValue(msg.getData(), new TypeReference<Map<String, Object>>() {});
                    msgMap.put("data", dataMap);
                } catch (Exception e) {
                    msgMap.put("data", msg.getData());
                }
            }
            messageList.add(msgMap);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("list", messageList);
        response.put("total", total);
        return response;
    }

    @GetMapping("/unread-count")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getUnreadCount(@CurrentUser Long userId) {
        System.out.println("=== getUnreadCount called ===");
        System.out.println("userId: " + userId);

        if (userId == null || userId <= 0) {
            Map<String, Object> result = new HashMap<>();
            result.put("count", 0);
            return result;
        }

        long count = messageService.countUnreadByUserId(userId);
        System.out.println("Unread count for user " + userId + ": " + count);

        Map<String, Object> result = new HashMap<>();
        result.put("count", count);
        return result;
    }

    @PutMapping("/{id}/read")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> markAsRead(@PathVariable Long id, @CurrentUser Long userId) {
        System.out.println("=== markAsRead called ===");
        System.out.println("id: " + id + ", userId: " + userId);

        if (userId == null || userId <= 0) {
            Map<String, Object> result = new HashMap<>();
            result.put("message", "用户未登录");
            return result;
        }

        messageService.markAsRead(id, userId);

        Map<String, Object> result = new HashMap<>();
        result.put("message", "标记成功");
        return result;
    }

    @DeleteMapping("/{id}")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> deleteMessage(@PathVariable Long id, @CurrentUser Long userId) {
        if (userId == null || userId <= 0) {
            Map<String, Object> result = new HashMap<>();
            result.put("message", "用户未登录");
            return result;
        }

        messageService.deleteMessage(id, userId);
        Map<String, Object> result = new HashMap<>();
        result.put("message", "删除成功");
        return result;
    }

    @PostMapping
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> createMessage(@CurrentUser Long userId, @RequestBody Map<String, Object> request) {
        String title = (String) request.get("title");
        String content = (String) request.get("content");
        String type = (String) request.getOrDefault("type", "system");
        Object toUserIdObj = request.get("toUserId");
        
        // 支持发送给指定用户
        if (toUserIdObj != null) {
            Long toUserId = ((Number) toUserIdObj).longValue();
            if (userId != null && userId > 0 && title != null && content != null) {
                Message msg = messageService.createMessage(toUserId, title, content, type);
                Map<String, Object> result = new HashMap<>();
                result.put("id", msg.getId());
                result.put("message", "创建成功");
                return result;
            }
        }
        
        // 兼容旧版本 - 发给自己
        if (userId != null && userId > 0 && title != null && content != null) {
            Message msg = messageService.createMessage(userId, title, content, type);
            Map<String, Object> result = new HashMap<>();
            result.put("id", msg.getId());
            result.put("message", "创建成功");
            return result;
        }

        Map<String, Object> result = new HashMap<>();
        result.put("message", "参数错误");
        return result;
    }

    @PostMapping("/read-all")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> markAllAsRead(@CurrentUser Long userId) {
        if (userId == null || userId <= 0) {
            Map<String, Object> result = new HashMap<>();
            result.put("message", "用户未登录");
            return result;
        }

        messageService.markAllAsRead(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("message", "全部标记为已读");
        return result;
    }

    @DeleteMapping("/read")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> deleteReadMessages(@CurrentUser Long userId) {
        if (userId == null || userId <= 0) {
            Map<String, Object> result = new HashMap<>();
            result.put("message", "用户未登录");
            return result;
        }

        int deleted = messageService.deleteReadMessages(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("message", "已删除" + deleted + "条已读消息");
        result.put("deleted", deleted);
        return result;
    }

    @GetMapping("/stats")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getMessageStats(@CurrentUser Long userId) {
        if (userId == null || userId <= 0) {
            Map<String, Object> result = new HashMap<>();
            result.put("total", 0);
            result.put("unread", 0);
            result.put("byType", new HashMap<>());
            return result;
        }

        List<Message> messages = messageService.getMessagesByUserId(userId);
        long unread = messages.stream().filter(m -> !m.getIsRead()).count();
        
        // 按类型统计
        Map<String, Long> byType = messages.stream()
            .collect(java.util.stream.Collectors.groupingBy(
                Message::getType, 
                java.util.stream.Collectors.counting()
            ));

        Map<String, Object> result = new HashMap<>();
        result.put("total", messages.size());
        result.put("unread", unread);
        result.put("read", messages.size() - unread);
        result.put("byType", byType);
        return result;
    }
}
