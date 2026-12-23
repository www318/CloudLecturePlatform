package com.cloudlecture.platform.repository;

import com.cloudlecture.platform.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Message> findByUserIdAndIsReadOrderByCreatedAtDesc(Long userId, Boolean isRead);
    long countByUserIdAndIsRead(Long userId, Boolean isRead);

    @Query("SELECT m FROM Message m WHERE m.userId = :userId AND m.content = :content AND m.type = 'friend' ORDER BY m.createdAt DESC")
    Optional<Message> findByUserIdAndContent(@Param("userId") Long userId, @Param("content") String content);
}
