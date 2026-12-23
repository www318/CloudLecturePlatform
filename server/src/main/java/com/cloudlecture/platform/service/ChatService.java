package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.ChatMessage;
import com.cloudlecture.platform.entity.Student;
import com.cloudlecture.platform.entity.Teacher;
import com.cloudlecture.platform.repository.ChatMessageRepository;
import com.cloudlecture.platform.mapper.UserMapper;
import com.cloudlecture.platform.mapper.StudentMapper;
import com.cloudlecture.platform.mapper.TeacherMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final UserMapper userMapper;
    private final StudentMapper studentMapper;
    private final TeacherMapper teacherMapper;

    public ChatService(ChatMessageRepository chatMessageRepository, UserMapper userMapper,
                       StudentMapper studentMapper, TeacherMapper teacherMapper) {
        this.chatMessageRepository = chatMessageRepository;
        this.userMapper = userMapper;
        this.studentMapper = studentMapper;
        this.teacherMapper = teacherMapper;
    }

    @Transactional
    public ChatMessage sendMessage(Long senderId, Long receiverId, String content) {
        ChatMessage message = new ChatMessage();
        message.setSenderId(senderId);

        // Get sender's real name
        String senderName = getUserName(senderId);
        message.setSenderName(senderName);

        message.setReceiverId(receiverId);
        message.setContent(content);
        message.setMessageType("text");
        message.setIsRead(false);
        message.setCreatedAt(LocalDateTime.now());

        // Generate conversation ID (smaller ID first to ensure consistency)
        Long minId = Math.min(senderId, receiverId);
        Long maxId = Math.max(senderId, receiverId);
        message.setConversationId("conv_" + minId + "_" + maxId);

        return chatMessageRepository.save(message);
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

        // Fallback to username
        return userMapper.findUsernameById(userId);
    }

    public List<ChatMessage> getConversation(Long userId1, Long userId2) {
        return chatMessageRepository.findConversationMessages(userId1, userId2);
    }

    public List<ChatMessage> getRecentMessages(Long userId) {
        return chatMessageRepository.findConversationMessages(userId, userId);
    }

    public List<ChatMessage> getUnreadMessages(Long userId) {
        return chatMessageRepository.findUnreadMessages(userId);
    }

    public long countUnreadMessages(Long userId) {
        return chatMessageRepository.countUnreadMessages(userId);
    }

    @Transactional
    public void markAsRead(Long messageId, Long userId) {
        chatMessageRepository.findById(messageId).ifPresent(msg -> {
            if (msg.getReceiverId().equals(userId)) {
                msg.setIsRead(true);
                chatMessageRepository.save(msg);
            }
        });
    }

    @Transactional
    public void markConversationAsRead(Long userId, Long partnerId) {
        List<ChatMessage> unreadMessages = chatMessageRepository.findConversationMessages(userId, partnerId)
            .stream()
            .filter(m -> m.getReceiverId().equals(userId) && !m.getIsRead())
            .toList();

        unreadMessages.forEach(msg -> {
            msg.setIsRead(true);
        });
        chatMessageRepository.saveAll(unreadMessages);
    }

    public List<Long> getConversationPartners(Long userId) {
        return chatMessageRepository.findConversationPartners(userId);
    }

    public ChatMessage getMessage(Long messageId) {
        return chatMessageRepository.findById(messageId).orElse(null);
    }

    public List<ChatMessage> getMessagesByConversation(String conversationId) {
        return chatMessageRepository.findByConversationId(conversationId);
    }

    // Get the last message for each conversation
    public List<ChatMessage> getLastMessagesPerConversation(Long userId) {
        List<Long> partners = getConversationPartners(userId);
        return partners.stream()
            .map(partnerId -> {
                List<ChatMessage> conversation = getConversation(userId, partnerId);
                return conversation.isEmpty() ? null : conversation.get(conversation.size() - 1);
            })
            .filter(msg -> msg != null)
            .toList();
    }

    @Transactional
    public void deleteMessage(Long messageId, Long userId) {
        chatMessageRepository.findById(messageId).ifPresent(msg -> {
            if (msg.getSenderId().equals(userId) || msg.getReceiverId().equals(userId)) {
                chatMessageRepository.delete(msg);
            }
        });
    }
}
