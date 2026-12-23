package com.cloudlecture.platform.repository;

import com.cloudlecture.platform.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    
    @Query("SELECT m FROM ChatMessage m WHERE " +
           "(m.senderId = :userId1 AND m.receiverId = :userId2) OR " +
           "(m.senderId = :userId2 AND m.receiverId = :userId1) " +
           "ORDER BY m.createdAt ASC")
    List<ChatMessage> findConversationMessages(@Param("userId1") Long userId1, @Param("userId2") Long userId2);
    
    @Query("SELECT m FROM ChatMessage m WHERE m.receiverId = :userId AND m.isRead = false ORDER BY m.createdAt DESC")
    List<ChatMessage> findUnreadMessages(@Param("userId") Long userId);
    
    @Query("SELECT COUNT(m) FROM ChatMessage m WHERE m.receiverId = :userId AND m.isRead = false")
    long countUnreadMessages(@Param("userId") Long userId);
    
    @Query("SELECT DISTINCT m.receiverId FROM ChatMessage m WHERE m.senderId = :userId " +
           "UNION SELECT DISTINCT m.senderId FROM ChatMessage m WHERE m.receiverId = :userId")
    List<Long> findConversationPartners(@Param("userId") Long userId);
    
    @Query("SELECT m FROM ChatMessage m WHERE m.conversationId = :conversationId ORDER BY m.createdAt ASC")
    List<ChatMessage> findByConversationId(@Param("conversationId") String conversationId);
    
    @Query("SELECT m.id FROM ChatMessage m WHERE m.createdAt < :cutoff")
    List<Long> findOldMessageIds(@Param("cutoff") LocalDateTime cutoff);
    
    @Modifying
    @Query("DELETE FROM ChatMessage m WHERE m.createdAt < :cutoff")
    int deleteOldMessages(@Param("cutoff") LocalDateTime cutoff);
}
