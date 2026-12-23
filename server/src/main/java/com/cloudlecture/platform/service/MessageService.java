package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.Message;
import com.cloudlecture.platform.repository.MessageRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class MessageService {

    private final MessageRepository messageRepository;

    public MessageService(MessageRepository messageRepository) {
        this.messageRepository = messageRepository;
    }

    public Message createMessage(Long userId, String title, String content, String type) {
        return createMessage(userId, title, content, type, null);
    }

    public Message createMessage(Long userId, String title, String content, String type, String dataJson) {
        Message message = new Message();
        message.setUserId(userId);
        message.setTitle(title);
        message.setContent(content);
        message.setType(type);
        message.setIsRead(false);
        message.setCreatedAt(LocalDateTime.now());
        message.setData(dataJson);
        return messageRepository.save(message);
    }

    public List<Message> getMessagesByUserId(Long userId) {
        return messageRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    /**
     * 更新好友申请消息状态为已接受
     * @param userId 接收者ID
     * @param senderName 发送者名称
     */
    public void updateFriendRequestToAccepted(Long userId, String senderName) {
        String expectedContent = senderName + " 申请加您为好友";
        messageRepository.findByUserIdAndContent(userId, expectedContent)
            .ifPresent(msg -> {
                msg.setType("friend_accepted");
                msg.setContent("已接受好友申请");
                // 保留原有的 data 字段
                messageRepository.save(msg);
            });
    }

    /**
     * 使用 requestId 更新好友申请消息状态为已接受
     * @param requestId 好友申请ID
     */
    public void updateFriendRequestToAcceptedByRequestId(Long requestId) {
        messageRepository.findById(requestId).ifPresent(msg -> {
            msg.setType("friend_accepted");
            msg.setContent("已接受好友申请");
            messageRepository.save(msg);
        });
    }

    /**
     * 使用 requestId 更新好友申请消息状态为已拒绝
     * @param requestId 好友申请ID
     */
    public void updateFriendRequestToRejectedByRequestId(Long requestId) {
        messageRepository.findById(requestId).ifPresent(msg -> {
            msg.setType("friend_rejected");
            msg.setContent("已拒绝好友申请");
            messageRepository.save(msg);
        });
    }

    /**
     * 更新好友申请消息状态为已拒绝
     * @param userId 接收者ID
     * @param senderName 发送者名称
     */
    public void updateFriendRequestToRejected(Long userId, String senderName) {
        String expectedContent = senderName + " 申请加您为好友";
        messageRepository.findByUserIdAndContent(userId, expectedContent)
            .ifPresent(msg -> {
                msg.setType("friend_rejected");
                msg.setContent("已拒绝好友申请");
                // 保留原有的 data 字段
                messageRepository.save(msg);
            });
    }

    public List<Message> getUnreadMessagesByUserId(Long userId) {
        return messageRepository.findByUserIdAndIsReadOrderByCreatedAtDesc(userId, false);
    }

    public long countUnreadByUserId(Long userId) {
        return messageRepository.countByUserIdAndIsRead(userId, false);
    }

    public void markAsRead(Long id, Long userId) {
        messageRepository.findById(id).ifPresent(msg -> {
            if (msg.getUserId().equals(userId)) {
                msg.setIsRead(true);
                messageRepository.save(msg);
            }
        });
    }

    public void markAllAsRead(Long userId) {
        List<Message> unreadMessages = getUnreadMessagesByUserId(userId);
        unreadMessages.forEach(msg -> msg.setIsRead(true));
        messageRepository.saveAll(unreadMessages);
    }

    public void deleteMessage(Long id, Long userId) {
        messageRepository.findById(id).ifPresent(msg -> {
            if (msg.getUserId().equals(userId)) {
                messageRepository.delete(msg);
            }
        });
    }

    public int deleteReadMessages(Long userId) {
        List<Message> readMessages = messageRepository.findByUserIdAndIsReadOrderByCreatedAtDesc(userId, true);
        messageRepository.deleteAll(readMessages);
        return readMessages.size();
    }

    // ========== 便捷方法：发送特定类型的消息 ==========

    /**
     * 发送作业截止提醒
     */
    public Message sendHomeworkDeadlineReminder(Long studentId, String homeworkTitle, String deadline) {
        String data = String.format("{\"homeworkTitle\":\"%s\",\"deadline\":\"%s\"}", homeworkTitle, deadline);
        return createMessage(studentId, "作业截止提醒", 
            "您有作业「" + homeworkTitle + "」即将截止，截止时间：" + deadline, 
            "homework_deadline", data);
    }

    /**
     * 发送课程报名通知
     */
    public Message sendCourseEnrollmentNotification(Long studentId, Long courseId, String courseName, boolean approved) {
        String title = approved ? "课程报名成功" : "课程报名审核中";
        String content = approved ? 
            "您已成功报名课程《" + courseName + "》" :
            "您报名的课程《" + courseName + "》正在审核中";
        String data = String.format("{\"courseId\":%d,\"courseName\":\"%s\",\"approved\":%b}", courseId, courseName, approved);
        return createMessage(studentId, title, content, "course_enrollment", data);
    }

    /**
     * 发送班级邀请
     */
    public Message sendClassInvite(Long studentId, Long classId, String className, String teacherName) {
        String data = String.format("{\"classId\":%d,\"className\":\"%s\",\"teacherName\":\"%s\"}", 
            classId, className, teacherName);
        return createMessage(studentId, "班级邀请", 
            teacherName + "邀请您加入班级《" + className + "》", 
            "class_invite", data);
    }

    /**
     * 发送系统公告
     */
    public Message sendAnnouncement(Long userId, String title, String content) {
        return createMessage(userId, title, content, "announcement", null);
    }

    /**
     * 广播系统消息给所有用户
     */
    public void broadcastMessage(String title, String content) {
        // 这里可以广播给所有用户，实际实现可能需要查询所有用户ID
        // 目前先不实现
    }
}
