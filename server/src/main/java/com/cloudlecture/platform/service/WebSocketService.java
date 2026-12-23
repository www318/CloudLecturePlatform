package com.cloudlecture.platform.service;

import com.cloudlecture.platform.config.WebSocketUserRegistry;
import com.cloudlecture.platform.dto.WebSocketMessage;
import com.cloudlecture.platform.entity.Message;
import com.cloudlecture.platform.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class WebSocketService {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketService.class);

    private final SimpMessagingTemplate messagingTemplate;
    private final WebSocketUserRegistry customUserRegistry;
    private final MessageService messageService;
    private final UserMapper userMapper;

    public WebSocketService(SimpMessagingTemplate messagingTemplate, 
                            WebSocketUserRegistry customUserRegistry,
                            MessageService messageService,
                            UserMapper userMapper) {
        this.messagingTemplate = messagingTemplate;
        this.customUserRegistry = customUserRegistry;
        this.messageService = messageService;
        this.userMapper = userMapper;
    }

    public void sendToUserViaTopic(String username, String messageType, WebSocketMessage message) {
        try {
            // 检查用户是否在线
            boolean isOnline = customUserRegistry.isUserOnline(username);
            logger.info("发送消息给用户 {} (在线: {}): {}", username, isOnline, message.getType());
            
            // 使用 STOMP 的用户目的地，自动路由到订阅 /user/{username}/queue/* 的客户端
            messagingTemplate.convertAndSendToUser(username, "/queue/notifications", message);
            logger.info("消息已发送给用户 {}: {}", username, message.getType());
            
            // 保存消息到数据库（确保消息不丢失）
            saveMessageToDatabase(username, message);
        } catch (Exception e) {
            logger.warn("发送消息给用户 {} 失败，消息已保存到数据库: {}", username, e.getMessage());
            // 即使WebSocket发送失败，也要保存到数据库
            try {
                saveMessageToDatabase(username, message);
            } catch (Exception saveError) {
                logger.error("保存消息到数据库失败: {}", saveError.getMessage());
            }
        }
    }

    public void sendToUser(String principalName, String destination, WebSocketMessage message) {
        try {
            boolean isOnline = customUserRegistry.isUserOnline(principalName);
            logger.info("发送消息给用户 {} (在线: {}): {}", principalName, isOnline, message.getType());
            
            messagingTemplate.convertAndSendToUser(
                principalName,
                destination,
                message
            );
            logger.info("消息已发送给用户 {}: {}", principalName, message.getType());
            
            // 保存消息到数据库
            saveMessageToDatabase(principalName, message);
        } catch (Exception e) {
            logger.warn("发送消息给用户 {} 失败，消息已保存到数据库: {}", principalName, e.getMessage());
            try {
                saveMessageToDatabase(principalName, message);
            } catch (Exception saveError) {
                logger.error("保存消息到数据库失败: {}", saveError.getMessage());
            }
        }
    }

    public void sendToAll(String destination, WebSocketMessage message) {
        try {
            messagingTemplate.convertAndSend(destination, message);
            logger.info("消息已广播: {}", message.getType());
        } catch (Exception e) {
            logger.error("广播消息失败: {}", e.getMessage());
        }
    }

    private void saveMessageToDatabase(String username, WebSocketMessage message) {
        try {
            Long userId = userMapper.findIdByUsername(username);
            if (userId != null) {
                String messageType = convertToMessageType(message.getType());
                // 对于聊天消息和好友申请，保存 data 字段
                String dataJson = null;
                if (message.getData() != null) {
                    try {
                        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                        dataJson = mapper.writeValueAsString(message.getData());
                    } catch (Exception e) {
                        logger.error("Failed to serialize message data", e);
                    }
                }
                messageService.createMessage(userId, message.getTitle(), message.getContent(), messageType, dataJson);
                logger.info("消息已保存到数据库 for userId: {}, type: {}", userId, messageType);
            }
        } catch (Exception e) {
            logger.error("保存消息到数据库失败: {}", e.getMessage());
        }
    }

    private String convertToMessageType(String wsType) {
        return switch (wsType) {
            case "HOMEWORK_SUBMITTED", "NEW_HOMEWORK" -> "homework";
            case "GRADE_PUBLISHED" -> "grade";
            case "CHAT_MESSAGE" -> "message";
            case "ANNOUNCEMENT" -> "system";
            case "FRIEND_REQUEST" -> "friend";
            case "FRIEND_ACCEPTED" -> "friend_accepted";
            case "FRIEND_REJECTED" -> "friend_rejected";
            case "LECTURE_APPROVED" -> "lecture_approved";
            case "LECTURE_REJECTED" -> "lecture_rejected";
            case "COURSE_APPROVED" -> "course_approved";
            case "COURSE_REJECTED" -> "course_rejected";
            case "POST_APPROVED" -> "post_approved";
            case "POST_REJECTED" -> "post_rejected";
            default -> "system";
        };
    }

    public void notifyHomeworkSubmitted(String username, Long teacherId, Long studentId, String homeworkTitle, String courseName, String senderAvatar, String senderName) {
        WebSocketMessage message = WebSocketMessage.builder()
            .type("HOMEWORK_SUBMITTED")
            .title("新作业提交")
            .content(String.format("学生提交了作业: %s (%s)", homeworkTitle, courseName))
            .data(Map.of(
                "teacherId", teacherId,
                "studentId", studentId,
                "homeworkTitle", homeworkTitle,
                "courseName", courseName,
                "senderAvatar", senderAvatar != null ? senderAvatar : "",
                "senderName", senderName != null ? senderName : "学生"
            ))
            .timestamp(System.currentTimeMillis())
            .build();

        sendToUserViaTopic(username, "HOMEWORK_SUBMITTED", message);
    }

    public void notifyGradePublished(String username, Long studentId, Long homeworkId, String homeworkTitle, Integer score, String senderAvatar, String senderName) {
        WebSocketMessage message = WebSocketMessage.builder()
            .type("GRADE_PUBLISHED")
            .title("成绩已发布")
            .content(String.format("您的作业 \"%s\" 已批改，成绩: %d分", homeworkTitle, score))
            .data(Map.of(
                "studentId", studentId,
                "homeworkId", homeworkId,
                "homeworkTitle", homeworkTitle,
                "score", score,
                "senderAvatar", senderAvatar != null ? senderAvatar : "",
                "senderName", senderName != null ? senderName : "老师"
            ))
            .timestamp(System.currentTimeMillis())
            .build();

        sendToUserViaTopic(username, "GRADE_PUBLISHED", message);
    }

    public void notifyNewHomework(String username, Long studentId, String homeworkTitle, String courseName, String deadline) {
        logger.info("=== notifyNewHomework START ===");
        logger.info("username: {}, studentId: {}, homeworkTitle: {}, courseName: {}", username, studentId, homeworkTitle, courseName);

        WebSocketMessage message = WebSocketMessage.builder()
            .type("NEW_HOMEWORK")
            .title("新作业发布")
            .content(String.format("课程 \"%s\" 发布新作业: %s", courseName, homeworkTitle))
            .data(Map.of(
                "studentId", studentId,
                "homeworkTitle", homeworkTitle,
                "courseName", courseName,
                "deadline", deadline
            ))
            .timestamp(System.currentTimeMillis())
            .build();

        logger.info("Sending to destination: /topic/user.{} with principal: {}", username);
        sendToUserViaTopic(username, "NEW_HOMEWORK", message);
        logger.info("=== notifyNewHomework END ===");
    }

    public void notifyCourseChange(String username, Long userId, String courseName, String action) {
        WebSocketMessage message = WebSocketMessage.builder()
            .type("COURSE_CHANGE")
            .title(action.equals("ENROLL") ? "选课成功" : "退课成功")
            .content(String.format("您已%s课程: %s", action.equals("ENROLL") ? "选" : "退", courseName))
            .data(Map.of(
                "courseName", courseName,
                "action", action
            ))
            .timestamp(System.currentTimeMillis())
            .build();

        sendToUserViaTopic(username, "COURSE_CHANGE", message);
    }

    public void notifyTeacherEnrollment(String username, Long teacherId, String studentName, String courseName, boolean enrolled) {
        WebSocketMessage message = WebSocketMessage.builder()
            .type(enrolled ? "STUDENT_ENROLLED" : "STUDENT_DROPPED")
            .title(enrolled ? "学生选课" : "学生退课")
            .content(String.format("%s %s了课程: %s", studentName, enrolled ? "选" : "退", courseName))
            .data(Map.of(
                "teacherId", teacherId,
                "studentName", studentName,
                "courseName", courseName,
                "enrolled", enrolled
            ))
            .timestamp(System.currentTimeMillis())
            .build();

        sendToUserViaTopic(username, "STUDENT_ENROLLED", message);
    }

    public void notifyAnnouncementPublished(String username, Long userId, String courseName, String title) {
        WebSocketMessage message = WebSocketMessage.builder()
            .type("ANNOUNCEMENT")
            .title("新公告")
            .content(String.format("课程 \"%s\" 发布新公告: %s", courseName, title))
            .data(Map.of(
                "courseName", courseName,
                "title", title
            ))
            .timestamp(System.currentTimeMillis())
            .build();

        sendToUserViaTopic(username, "ANNOUNCEMENT", message);
    }

    public void broadcastSystemMessage(String title, String content) {
        WebSocketMessage message = WebSocketMessage.builder()
            .type("SYSTEM")
            .title(title)
            .content(content)
            .timestamp(System.currentTimeMillis())
            .build();

        sendToAll("/topic/public", message);
    }

    public void notifyFriendRequest(String username, Long requestId, Long fromUserId, String fromUserName, String fromUserAvatar, String remark) {
        WebSocketMessage message = WebSocketMessage.builder()
            .type("FRIEND_REQUEST")
            .title("新好友申请")
            .content(String.format("%s 申请加您为好友", fromUserName))
            .data(Map.of(
                "requestId", requestId,
                "fromUserId", fromUserId,
                "fromUserName", fromUserName,
                "fromUserAvatar", fromUserAvatar != null ? fromUserAvatar : "",
                "remark", remark != null ? remark : ""
            ))
            .timestamp(System.currentTimeMillis())
            .build();

        sendToUserViaTopic(username, "FRIEND_REQUEST", message);
    }

    public void notifyFriendAccepted(String username, Long friendId, String friendName, String friendAvatar) {
        WebSocketMessage message = WebSocketMessage.builder()
            .type("FRIEND_ACCEPTED")
            .title("好友申请已通过")
            .content(String.format("%s 已同意您的好友申请", friendName))
            .data(Map.of(
                "friendId", friendId,
                "fromUserId", friendId,
                "fromUserName", friendName,
                "fromUserAvatar", friendAvatar != null ? friendAvatar : "",
                "friendName", friendName
            ))
            .timestamp(System.currentTimeMillis())
            .build();

        sendToUserViaTopic(username, "FRIEND_ACCEPTED", message);
    }

    public void notifyFriendRejected(String username, Long friendId, String friendName, String friendAvatar) {
        WebSocketMessage message = WebSocketMessage.builder()
            .type("FRIEND_REJECTED")
            .title("好友申请已拒绝")
            .content(String.format("%s 已拒绝您的好友申请", friendName))
            .data(Map.of(
                "friendId", friendId,
                "fromUserId", friendId,
                "fromUserName", friendName,
                "fromUserAvatar", friendAvatar != null ? friendAvatar : "",
                "friendName", friendName
            ))
            .timestamp(System.currentTimeMillis())
            .build();

        sendToUserViaTopic(username, "FRIEND_REJECTED", message);
    }

    public void notifyLectureApproved(String username, Long lectureId, String lectureTitle) {
        WebSocketMessage message = WebSocketMessage.builder()
            .type("LECTURE_APPROVED")
            .title("讲义审核通过")
            .content(String.format("您的讲义《%s》已审核通过", lectureTitle))
            .data(Map.of(
                "lectureId", lectureId,
                "lectureTitle", lectureTitle
            ))
            .timestamp(System.currentTimeMillis())
            .build();

        sendToUserViaTopic(username, "LECTURE_APPROVED", message);
    }

    public void notifyLectureRejected(String username, Long lectureId, String lectureTitle, String reason) {
        WebSocketMessage message = WebSocketMessage.builder()
            .type("LECTURE_REJECTED")
            .title("讲义审核未通过")
            .content(String.format("您的讲义《%s》未通过审核，原因：%s", lectureTitle, reason))
            .data(Map.of(
                "lectureId", lectureId,
                "lectureTitle", lectureTitle,
                "rejectReason", reason
            ))
            .timestamp(System.currentTimeMillis())
            .build();

        sendToUserViaTopic(username, "LECTURE_REJECTED", message);
    }

    public void notifyCourseApproved(String username, Long courseId, String courseName) {
        WebSocketMessage message = WebSocketMessage.builder()
            .type("COURSE_APPROVED")
            .title("课程审核通过")
            .content(String.format("您报名的课程《%s》已审核通过，可以在讲义库中查看该课程的资料", courseName))
            .data(Map.of(
                "courseId", courseId,
                "courseName", courseName
            ))
            .timestamp(System.currentTimeMillis())
            .build();

        sendToUserViaTopic(username, "COURSE_APPROVED", message);
    }

    public void notifyCourseRejected(String username, Long courseId, String courseName, String reason) {
        WebSocketMessage message = WebSocketMessage.builder()
            .type("COURSE_REJECTED")
            .title("课程审核未通过")
            .content(String.format("您的课程《%s》未通过审核，原因：%s", courseName, reason != null ? reason : ""))
            .data(Map.of(
                "courseId", courseId,
                "courseName", courseName,
                "rejectReason", reason != null ? reason : ""
            ))
            .timestamp(System.currentTimeMillis())
            .build();

        sendToUserViaTopic(username, "COURSE_REJECTED", message);
    }

    public void notifyPostApproved(String username, Long postId, String postTitle) {
        WebSocketMessage message = WebSocketMessage.builder()
            .type("POST_APPROVED")
            .title("帖子审核通过")
            .content(String.format("您的帖子《%s》已审核通过并发布", postTitle))
            .data(Map.of(
                "postId", postId,
                "postTitle", postTitle
            ))
            .timestamp(System.currentTimeMillis())
            .build();

        sendToUserViaTopic(username, "POST_APPROVED", message);
    }

    public void notifyPostRejected(String username, Long postId, String postTitle, String reason) {
        WebSocketMessage message = WebSocketMessage.builder()
            .type("POST_REJECTED")
            .title("帖子审核未通过")
            .content(String.format("您的帖子《%s》未通过审核，原因：%s", postTitle, reason != null ? reason : ""))
            .data(Map.of(
                "postId", postId,
                "postTitle", postTitle,
                "rejectReason", reason != null ? reason : ""
            ))
            .timestamp(System.currentTimeMillis())
            .build();

        sendToUserViaTopic(username, "POST_REJECTED", message);
    }

    // 通用通知方法 - 用于勋章、存储空间申请等
    public void sendNotification(Long userId, String type, String title, String content) {
        try {
            // 通过userId查找username
            String username = userMapper.findUsernameById(userId);
            if (username == null) {
                logger.warn("找不到用户ID {} 的用户名", userId);
                return;
            }

            WebSocketMessage message = WebSocketMessage.builder()
                .type(type)
                .title(title)
                .content(content)
                .timestamp(System.currentTimeMillis())
                .build();

            sendToUserViaTopic(username, type, message);
        } catch (Exception e) {
            logger.error("发送通知给用户 {} 失败: {}", userId, e.getMessage());
        }
    }
}
