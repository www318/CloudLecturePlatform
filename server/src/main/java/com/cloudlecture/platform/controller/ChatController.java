package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.dto.WebSocketMessage;
import com.cloudlecture.platform.entity.ChatMessage;
import com.cloudlecture.platform.entity.Class;
import com.cloudlecture.platform.entity.Student;
import com.cloudlecture.platform.entity.Teacher;
import com.cloudlecture.platform.mapper.StudentMapper;
import com.cloudlecture.platform.mapper.TeacherMapper;
import com.cloudlecture.platform.mapper.TeachingClassMapper;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.ChatService;
import com.cloudlecture.platform.service.FriendshipService;
import com.cloudlecture.platform.service.WebSocketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    @Autowired
    private WebSocketService webSocketService;

    @Autowired
    private FriendshipService friendshipService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private TeachingClassMapper teachingClassMapper;

    @PostMapping("/messages")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> sendMessage(
            @RequestBody Map<String, Object> request,
            @RequestAttribute("userId") Long userId,
            @RequestAttribute("role") String role) {
        
        System.out.println("=== Send message debug ===");
        System.out.println("request: " + request);
        
        // 处理接收者ID，支持数字和以 "T" 开头的字符串
        Object receiverIdObj = request.get("receiverId");
        Long receiverId;
        
        if (receiverIdObj instanceof Number) {
            // 如果是数字类型，直接使用
            receiverId = ((Number) receiverIdObj).longValue();
            System.out.println("receiverId as number: " + receiverId);
        } else if (receiverIdObj instanceof String) {
            // 如果是字符串类型
            String receiverIdStr = (String) receiverIdObj;
            System.out.println("receiverId as string: " + receiverIdStr);
            
            if (receiverIdStr.startsWith("T")) {
                // 以 "T" 开头，表示老师
                try {
                    Long teacherId = Long.parseLong(receiverIdStr.substring(1));
                    System.out.println("Teacher ID from frontend: " + teacherId);
                    receiverId = jdbcTemplate.queryForObject(
                        "SELECT user_id FROM teachers WHERE id = ?", Long.class, teacherId);
                    System.out.println("Found user_id for teacher: " + receiverId);
                } catch (Exception e) {
                    System.out.println("Error looking up teacher: " + e.getMessage());
                    receiverId = Long.parseLong(receiverIdStr.substring(1));
                }
            } else {
                // 纯数字字符串
                receiverId = Long.parseLong(receiverIdStr);
            }
        } else {
            // 其他类型，尝试转换
            receiverId = Long.parseLong(receiverIdObj.toString());
        }
        
        System.out.println("Final receiverId: " + receiverId);
        
        String content = (String) request.get("content");
        
        if (content == null || content.trim().isEmpty()) {
            Map<String, Object> error = new HashMap<>();
            error.put("message", "消息内容不能为空");
            return error;
        }
        
        // 验证发送权限
        System.out.println("=== Message permission check ===");
        System.out.println("Current userId: " + userId + ", role: " + role);
        System.out.println("Receiver userId: " + receiverId);
        
        // 直接查询 friendships 表
        List<Map<String, Object>> friendships = jdbcTemplate.queryForList(
            "SELECT * FROM friendships WHERE (user_id = ? AND friend_id = ?) OR (user_id = ? AND friend_id = ?)",
            userId, receiverId, receiverId, userId);
        System.out.println("Friendships found: " + friendships.size());
        for (Map<String, Object> f : friendships) {
            System.out.println("  Friendship: " + f);
        }
        
        boolean isFriend = friendshipService.areFriends(userId, receiverId);
        System.out.println("Are they friends (service)? " + isFriend);
        
        boolean canSend = false;
        String reason = "";
        
        if ("student".equals(role)) {
            // 学生发消息给老师：需要先加好友
            if (isFriend) {
                canSend = true;
            } else {
                reason = "请先添加对方为好友";
            }
        } else if ("teacher".equals(role)) {
            // 老师发消息给学生：检查是否是自己班级的学生
            Student student = studentMapper.findByUserId(receiverId);
            if (student != null && student.getClassId() != null) {
                List<Class> myClasses = teachingClassMapper.findByTeacherId(userId);
                Set<Long> myClassIds = new HashSet<>();
                for (Class clazz : myClasses) {
                    myClassIds.add(clazz.getId());
                }
                
                if (myClassIds.contains(student.getClassId())) {
                    canSend = true; // 是自己班级的学生
                } else if (isFriend) {
                    canSend = true; // 是好友
                } else {
                    reason = "该学生不是您班级的学生，请先添加对方为好友";
                }
            } else if (isFriend) {
                canSend = true;
            } else {
                reason = "请先添加对方为好友";
            }
        } else {
            canSend = true; // admin 可以发给任何人
        }
        
        if (!canSend) {
            Map<String, Object> error = new HashMap<>();
            error.put("code", 403);
            error.put("message", reason);
            return error;
        }
        
        // 发送消息
        ChatMessage message = chatService.sendMessage(userId, receiverId, content);
        
        // 使用 JdbcTemplate 直接查询用户名
        String actualReceiverUsername = jdbcTemplate.queryForObject(
            "SELECT username FROM users WHERE id = ?", String.class, receiverId);
        System.out.println("=== Receiver lookup: id=" + receiverId + ", username=" + actualReceiverUsername + " ===");
        
        // 发送 WebSocket 通知给接收者
        if (actualReceiverUsername != null) {
            // 获取发送者的真实姓名和头像
            String senderName = getUserName(userId);
            String senderAvatar = getUserAvatar(userId);
            
            WebSocketMessage wsMessage = WebSocketMessage.builder()
                .type("CHAT_MESSAGE")
                .title("新消息")
                .content(content)
                .data(Map.of(
                    "senderId", userId,
                    "receiverId", receiverId,
                    "senderName", senderName,
                    "senderAvatar", senderAvatar != null ? senderAvatar : "",
                    "messageId", message.getId()
                ))
                .timestamp(System.currentTimeMillis())
                .build();
            
            webSocketService.sendToUserViaTopic(actualReceiverUsername, "CHAT_MESSAGE", wsMessage);
            System.out.println("=== WebSocket notification sent to: " + actualReceiverUsername + " ===");
        } else {
            System.out.println("=== receiverUsername is null, skipping WebSocket notification ===");
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("id", message.getId());
        result.put("senderId", message.getSenderId());
        result.put("receiverId", message.getReceiverId());
        result.put("content", message.getContent());
        result.put("createdAt", message.getCreatedAt().toString());
        result.put("conversationId", message.getConversationId());
        return result;
    }

    @GetMapping("/messages")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getMessages(
            @RequestParam String partnerId,
            @RequestAttribute("userId") Long userId) {
        
        // 处理合作伙伴ID，可能带有 "T" 前缀
        Long actualPartnerId;
        if (partnerId.startsWith("T")) {
            try {
                Long teacherId = Long.parseLong(partnerId.substring(1));
                actualPartnerId = jdbcTemplate.queryForObject(
                    "SELECT user_id FROM teachers WHERE id = ?", Long.class, teacherId);
            } catch (Exception e) {
                actualPartnerId = Long.parseLong(partnerId.substring(1));
            }
        } else {
            actualPartnerId = Long.parseLong(partnerId);
        }
        
        List<ChatMessage> messages = chatService.getConversation(userId, actualPartnerId);
        
        chatService.markConversationAsRead(userId, actualPartnerId);
        
        // 使用 JdbcTemplate 查询伙伴名称
        String partnerUsername = jdbcTemplate.queryForObject(
            "SELECT username FROM users WHERE id = ?", String.class, actualPartnerId);
        final String partnerName = partnerUsername != null ? partnerUsername : "用户" + actualPartnerId;
        
        List<Map<String, Object>> resultList = messages.stream().map(msg -> {
            Map<String, Object> msgMap = new HashMap<>();
            msgMap.put("id", msg.getId());
            msgMap.put("senderId", msg.getSenderId());
            msgMap.put("receiverId", msg.getReceiverId());
            msgMap.put("content", msg.getContent());
            msgMap.put("messageType", msg.getMessageType());
            msgMap.put("isRead", msg.getIsRead());
            msgMap.put("createdAt", msg.getCreatedAt().toString());
            msgMap.put("conversationId", msg.getConversationId());
            msgMap.put("partnerName", partnerName);

            // 获取发送者的真实姓名和头像
            Long senderId = msg.getSenderId();
            String senderName = getUserName(senderId);
            String senderAvatar = getUserAvatar(senderId);
            msgMap.put("senderName", senderName);
            msgMap.put("senderAvatar", senderAvatar != null ? senderAvatar : "");

            return msgMap;
        }).toList();
        
        Map<String, Object> result = new HashMap<>();
        result.put("list", resultList);
        result.put("total", messages.size());
        return result;
    }

    @GetMapping("/conversations")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getConversations(@RequestAttribute("userId") Long userId) {
        List<ChatMessage> lastMessages = chatService.getLastMessagesPerConversation(userId);
        
        // Add partner info to each message using JdbcTemplate
        List<Map<String, Object>> resultList = lastMessages.stream().map(msg -> {
            Map<String, Object> msgMap = new HashMap<>();
            msgMap.put("id", msg.getId());
            msgMap.put("senderId", msg.getSenderId());
            msgMap.put("receiverId", msg.getReceiverId());
            msgMap.put("content", msg.getContent());
            msgMap.put("messageType", msg.getMessageType());
            msgMap.put("isRead", msg.getIsRead());
            msgMap.put("createdAt", msg.getCreatedAt().toString());
            msgMap.put("conversationId", msg.getConversationId());
            
            // Get partner info (the other person in the conversation)
            Long partnerId = msg.getSenderId().equals(userId) ? msg.getReceiverId() : msg.getSenderId();
            String partnerUsername = jdbcTemplate.queryForObject(
                "SELECT username FROM users WHERE id = ?", String.class, partnerId);
            
            msgMap.put("partnerId", partnerId);
            msgMap.put("partnerName", partnerUsername != null ? partnerUsername : "用户" + partnerId);
            
            // Get partner avatar
            String partnerAvatar = getUserAvatar(partnerId);
            msgMap.put("partnerAvatar", partnerAvatar != null ? partnerAvatar : "");
            
            return msgMap;
        }).toList();
        
        Map<String, Object> result = new HashMap<>();
        result.put("list", resultList);
        result.put("total", resultList.size());
        return result;
    }

    @GetMapping("/unread-count")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getUnreadCount(@RequestAttribute("userId") Long userId) {
        long count = chatService.countUnreadMessages(userId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("count", count);
        return result;
    }

    @PutMapping("/messages/{id}/read")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> markAsRead(
            @PathVariable Long id,
            @RequestAttribute("userId") Long userId) {
        
        chatService.markAsRead(id, userId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("message", "标记成功");
        return result;
    }

    @PostMapping("/conversations/{partnerId}/read")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> markConversationAsRead(
            @PathVariable String partnerId,
            @RequestAttribute("userId") Long userId) {
        
        // 处理合作伙伴ID，可能带有 "T" 前缀
        Long actualPartnerId;
        if (partnerId.startsWith("T")) {
            try {
                Long teacherId = Long.parseLong(partnerId.substring(1));
                actualPartnerId = jdbcTemplate.queryForObject(
                    "SELECT user_id FROM teachers WHERE id = ?", Long.class, teacherId);
            } catch (Exception e) {
                actualPartnerId = Long.parseLong(partnerId.substring(1));
            }
        } else {
            actualPartnerId = Long.parseLong(partnerId);
        }
        
        chatService.markConversationAsRead(userId, actualPartnerId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("message", "标记成功");
        return result;
    }

    @DeleteMapping("/messages/{id}")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> deleteMessage(
            @PathVariable Long id,
            @RequestAttribute("userId") Long userId) {

        chatService.deleteMessage(id, userId);

        Map<String, Object> result = new HashMap<>();
        result.put("message", "删除成功");
        return result;
    }

    /**
     * 根据用户ID获取用户的真实姓名
     */
    private String getUserName(Long userId) {
        // 首先尝试从学生表获取姓名
        Student student = studentMapper.findByUserId(userId);
        if (student != null && student.getName() != null) {
            return student.getName();
        }
        
        // 如果不是学生，尝试从教师表获取姓名
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher != null && teacher.getName() != null) {
            return teacher.getName();
        }
        
        // 如果都获取不到，返回"用户" + id
        return "用户" + userId;
    }
    
    /**
     * 根据用户ID获取用户的头像
     */
    private String getUserAvatar(Long userId) {
        // 首先尝试从学生表获取头像
        Student student = studentMapper.findByUserId(userId);
        if (student != null && student.getAvatar() != null) {
            return student.getAvatar();
        }
        
        // 如果不是学生，尝试从教师表获取头像
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher != null && teacher.getAvatar() != null) {
            return teacher.getAvatar();
        }
        
        return null;
    }
}
