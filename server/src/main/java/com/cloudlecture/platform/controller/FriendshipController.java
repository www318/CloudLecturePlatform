package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.Friendship;
import com.cloudlecture.platform.entity.Student;
import com.cloudlecture.platform.entity.Teacher;
import com.cloudlecture.platform.mapper.UserMapper;
import com.cloudlecture.platform.mapper.StudentMapper;
import com.cloudlecture.platform.mapper.TeacherMapper;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.FriendshipService;
import com.cloudlecture.platform.service.MessageService;
import com.cloudlecture.platform.service.WebSocketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/friendships")
public class FriendshipController {

    @Autowired
    private FriendshipService friendshipService;

    @Autowired
    private WebSocketService webSocketService;

    @Autowired
    private MessageService messageService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @PostMapping
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> sendFriendRequest(
            @RequestBody Map<String, Object> request,
            @RequestAttribute("userId") Long userId) {
        
        System.out.println("=== sendFriendRequest ===");
        System.out.println("userId: " + userId);
        System.out.println("request: " + request);
        
        Long friendId = Long.parseLong(request.get("friendId").toString());
        String senderName = request.get("senderName") != null ? request.get("senderName").toString() : null;
        String remark = request.get("remark") != null ? request.get("remark").toString() : null;

        System.out.println("friendId: " + friendId);
        System.out.println("senderName: " + senderName);
        System.out.println("remark: " + remark);

        // If senderName not provided, get from database
        if (senderName == null || senderName.isEmpty()) {
            senderName = getUserName(userId);
        }
        System.out.println("Final senderName: " + senderName);

        // Cannot add yourself as friend
        if (friendId.equals(userId)) {
            Map<String, Object> error = new HashMap<>();
            error.put("message", "不能添加自己为好友");
            return error;
        }
        
        Friendship friendship = friendshipService.sendFriendRequest(userId, friendId, remark);

        // Get sender username (not name, that's already in senderName)
        String senderUsername = userMapper.findUsernameById(userId);
        System.out.println("senderUsername: " + senderUsername);

        // Get receiver username
        String receiverUsername = userMapper.findUsernameById(friendId);
        System.out.println("receiverUsername: " + receiverUsername);

        // Get sender avatar
        String senderAvatar = "";
        Student student = studentMapper.findByUserId(userId);
        if (student != null && student.getAvatar() != null) {
            senderAvatar = student.getAvatar();
        } else {
            Teacher teacher = teacherMapper.findByUserId(userId);
            if (teacher != null && teacher.getAvatar() != null) {
                senderAvatar = teacher.getAvatar();
            }
        }

        // Send WebSocket notification to receiver with sender's real name and avatar
        if (receiverUsername != null) {
            webSocketService.notifyFriendRequest(receiverUsername, friendship.getId(), userId, senderName, senderAvatar, remark);
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("id", friendship.getId());
        result.put("userId", friendship.getUserId());
        result.put("friendId", friendship.getFriendId());
        result.put("remark", friendship.getRemark());
        result.put("status", friendship.getStatus());
        result.put("message", "好友申请已发送");
        return result;
    }

    @PutMapping("/{id}/accept")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> acceptRequest(
            @PathVariable Long id,
            @RequestAttribute("userId") Long userId) {
        
        Friendship friendship = friendshipService.acceptFriendRequest(id, userId);
        
        Map<String, Object> result = new HashMap<>();
        if (friendship != null) {
            // Get acceptor info
            String acceptorUsername = userMapper.findUsernameById(userId);
            String acceptorName = getUserName(userId);

            // Get acceptor avatar
            String acceptorAvatar = "";
            Student student = studentMapper.findByUserId(userId);
            if (student != null && student.getAvatar() != null) {
                acceptorAvatar = student.getAvatar();
            } else {
                Teacher teacher = teacherMapper.findByUserId(userId);
                if (teacher != null && teacher.getAvatar() != null) {
                    acceptorAvatar = teacher.getAvatar();
                }
            }

            // Get sender (original requester) info
            Long senderId = friendship.getUserId();
            String senderUsername = userMapper.findUsernameById(senderId);
            String senderName = getUserName(senderId);

            // Update the friend request message status for the acceptor
            // This will change the message type from 'friend' to 'friend_accepted'
            messageService.updateFriendRequestToAcceptedByRequestId(id);

            // Send WebSocket notification to sender with acceptor's real name and avatar
            // Note: Message is saved to database automatically by WebSocketService.sendToUserViaTopic
            if (senderUsername != null) {
                webSocketService.notifyFriendAccepted(senderUsername, userId, acceptorName, acceptorAvatar);
            }

            result.put("message", "已接受好友申请");
        } else {
            result.put("message", "接受失败");
        }
        return result;
    }

    @PutMapping("/{id}/reject")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> rejectRequest(
            @PathVariable Long id,
            @RequestAttribute("userId") Long userId) {
        
        System.out.println("=== rejectRequest ===");
        System.out.println("requestId: " + id);
        System.out.println("current userId: " + userId);
        
        Friendship friendship = friendshipService.rejectFriendRequest(id, userId);
        
        System.out.println("friendship found: " + (friendship != null));
        if (friendship != null) {
            System.out.println("friendship userId: " + friendship.getUserId());
            System.out.println("friendship friendId: " + friendship.getFriendId());
        }
        
        Map<String, Object> result = new HashMap<>();
        if (friendship != null) {
            // Get rejector info
            String rejectorName = getUserName(userId);

            // Get rejector avatar
            String rejectorAvatar = "";
            Student student = studentMapper.findByUserId(userId);
            if (student != null && student.getAvatar() != null) {
                rejectorAvatar = student.getAvatar();
            } else {
                Teacher teacher = teacherMapper.findByUserId(userId);
                if (teacher != null && teacher.getAvatar() != null) {
                    rejectorAvatar = teacher.getAvatar();
                }
            }

            // Get sender (original requester) info
            Long senderId = friendship.getUserId();
            String senderUsername = userMapper.findUsernameById(senderId);
            String senderName = getUserName(senderId);

            // Update the friend request message status for the rejector
            // This will change the message type from 'friend' to 'friend_rejected'
            messageService.updateFriendRequestToRejectedByRequestId(id);

            // Send WebSocket notification to sender with rejector's real name and avatar
            // Note: Message is saved to database automatically by WebSocketService.sendToUserViaTopic
            if (senderUsername != null) {
                webSocketService.notifyFriendRejected(senderUsername, userId, rejectorName, rejectorAvatar);
            }

            result.put("message", "已拒绝好友申请");
        } else {
            result.put("message", "拒绝失败");
        }
        return result;
    }

    @GetMapping("/pending")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getPendingRequests(@RequestAttribute("userId") Long userId) {
        // Get both received requests (where current user is the receiver) and sent requests
        List<Friendship> receivedRequests = friendshipService.getPendingRequests(userId);
        List<Friendship> sentRequests = friendshipService.getSentRequests(userId);
        
        // Combine both lists
        List<Friendship> allRequests = new java.util.ArrayList<>();
        allRequests.addAll(receivedRequests);
        allRequests.addAll(sentRequests);
        
        // Enrich with sender details
        List<Map<String, Object>> enrichedRequests = new java.util.ArrayList<>();
        for (Friendship req : allRequests) {
            Map<String, Object> enriched = new java.util.HashMap<>();
            enriched.put("id", req.getId());
            enriched.put("userId", req.getUserId());
            enriched.put("friendId", req.getFriendId());
            enriched.put("remark", req.getRemark());
            enriched.put("status", req.getStatus());
            enriched.put("createdAt", req.getCreatedAt());
            
            // Get sender info (the person who sent the request)
            Map<String, Object> userInfo = getUserInfo(req.getUserId());
            enriched.putAll(userInfo);
            
            enrichedRequests.add(enriched);
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("list", enrichedRequests);
        result.put("total", enrichedRequests.size());
        return result;
    }

    @GetMapping("/sent")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getSentRequests(@RequestAttribute("userId") Long userId) {
        List<Friendship> requests = friendshipService.getSentRequests(userId);
        
        // Enrich with receiver details
        List<Map<String, Object>> enrichedRequests = new java.util.ArrayList<>();
        for (Friendship req : requests) {
            Map<String, Object> enriched = new java.util.HashMap<>();
            enriched.put("id", req.getId());
            enriched.put("userId", req.getUserId());
            enriched.put("friendId", req.getFriendId());
            enriched.put("remark", req.getRemark());
            enriched.put("status", req.getStatus());
            enriched.put("createdAt", req.getCreatedAt());
            
            // Get receiver info
            Map<String, Object> userInfo = getUserInfo(req.getFriendId());
            enriched.putAll(userInfo);
            
            enrichedRequests.add(enriched);
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("list", enrichedRequests);
        result.put("total", enrichedRequests.size());
        return result;
    }

    @GetMapping("/user/{userId}")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getUserById(@PathVariable Long userId) {
        return getUserInfo(userId);
    }

    @GetMapping
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getFriends(@RequestAttribute("userId") Long userId) {
        List<Long> friendIds = friendshipService.getAcceptedFriendIds(userId);

        // Enrich with friend details
        List<Map<String, Object>> enrichedFriends = new java.util.ArrayList<>();
        for (Long friendId : friendIds) {
            Map<String, Object> friendInfo = getUserInfo(friendId);
            enrichedFriends.add(friendInfo);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("list", enrichedFriends);
        result.put("total", enrichedFriends.size());
        return result;
    }

    @DeleteMapping("/{friendId}")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> deleteFriendship(
            @PathVariable Long friendId,
            @RequestAttribute("userId") Long userId) {

        System.out.println("=== deleteFriendship ===");
        System.out.println("current userId: " + userId);
        System.out.println("friendId to delete: " + friendId);

        friendshipService.deleteFriendship(userId, friendId);

        Map<String, Object> result = new HashMap<>();
        result.put("message", "已删除好友关系");
        return result;
    }

    private String getUserName(Long userId) {
        // Try student first
        Student student = studentMapper.findByUserId(userId);
        if (student != null && student.getName() != null) {
            return student.getName();
        }
        // Try teacher
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher != null && teacher.getName() != null) {
            return teacher.getName();
        }
        // Fall back to username
        return userMapper.findUsernameById(userId);
    }

    private Map<String, Object> getUserInfo(Long userId) {
        Map<String, Object> info = new HashMap<>();
        info.put("userId", userId);
        
        // Try student first
        Student student = studentMapper.findByUserId(userId);
        if (student != null) {
            info.put("name", student.getName() != null ? student.getName() : "未知学生");
            info.put("role", "学生");
            info.put("avatar", student.getAvatar());
            info.put("group", "软件学院 " + (student.getLevel() != null ? student.getLevel() : 1) + "班");
            return info;
        }
        
        // Try teacher
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher != null) {
            info.put("name", teacher.getName() != null ? teacher.getName() : "未知教师");
            info.put("role", "教师");
            info.put("avatar", teacher.getAvatar());
            info.put("group", teacher.getLevel() != null ? "等级" + teacher.getLevel() : "教师");
            return info;
        }
        
        // Fallback
        info.put("name", "用户" + userId);
        info.put("role", "未知");
        info.put("avatar", "");
        info.put("group", "");
        return info;
    }

    private String getUserRole(Long userId) {
        // Try student first
        Student student = studentMapper.findByUserId(userId);
        if (student != null) {
            return "student";
        }
        
        // Try teacher
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher != null) {
            return "teacher";
        }
        
        return "unknown";
    }
}
