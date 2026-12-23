package com.cloudlecture.platform.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import com.cloudlecture.platform.repository.ChatMessageRepository;

import java.time.LocalDateTime;

@Component
public class MessageCleanupTask {

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Scheduled(fixedRate = 86400000) // 每天运行一次
    @Transactional
    public void cleanupOldMessages() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(2);
        int count = chatMessageRepository.deleteOldMessages(cutoff);
        
        if (count > 0) {
            System.out.println("[MessageCleanup] Deleted " + count + " messages older than: " + cutoff);
        } else {
            System.out.println("[MessageCleanup] No old messages found to delete");
        }
    }
}
