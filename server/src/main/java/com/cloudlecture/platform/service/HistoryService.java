package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.History;
import com.cloudlecture.platform.mapper.HistoryMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class HistoryService {

    @Autowired
    private HistoryMapper historyMapper;

    public List<History> getUserHistory(Long userId) {
        return historyMapper.findByUserId(userId);
    }

    public List<History> getRecentHistory(Long userId, Integer limit) {
        return historyMapper.findRecentByUserId(userId, limit);
    }

    // 计算用户总学习时长（分钟）
    public int getTotalStudyMinutes(Long userId) {
        List<History> histories = historyMapper.findByUserId(userId);
        int totalMinutes = 0;
        
        for (History history : histories) {
            if (history.getWatchDuration() != null) {
                totalMinutes += history.getWatchDuration();
            }
        }
        
        return totalMinutes;
    }

    // 计算用户总学习时长（小时）
    public double getTotalStudyHours(Long userId) {
        return getTotalStudyMinutes(userId) / 60.0;
    }

    // 计算今日学习时长
    public int getTodayStudyMinutes(Long userId) {
        List<History> histories = historyMapper.findByUserId(userId);
        LocalDateTime today = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        int todayMinutes = 0;
        
        for (History history : histories) {
            if (history.getCreatedAt() != null && 
                history.getCreatedAt().isAfter(today) && 
                history.getWatchDuration() != null) {
                todayMinutes += history.getWatchDuration();
            }
        }
        
        return todayMinutes;
    }

    // 计算本周学习时长
    public int getWeeklyStudyMinutes(Long userId) {
        List<History> histories = historyMapper.findByUserId(userId);
        LocalDateTime weekStart = LocalDateTime.now().minusDays(7);
        int weeklyMinutes = 0;
        
        for (History history : histories) {
            if (history.getCreatedAt() != null && 
                history.getCreatedAt().isAfter(weekStart) && 
                history.getWatchDuration() != null) {
                weeklyMinutes += history.getWatchDuration();
            }
        }
        
        return weeklyMinutes;
    }

    // 计算每月学习时长
    public int getMonthlyStudyMinutes(Long userId) {
        List<History> histories = historyMapper.findByUserId(userId);
        LocalDateTime monthStart = LocalDateTime.now().minusDays(30);
        int monthlyMinutes = 0;
        
        for (History history : histories) {
            if (history.getCreatedAt() != null && 
                history.getCreatedAt().isAfter(monthStart) && 
                history.getWatchDuration() != null) {
                monthlyMinutes += history.getWatchDuration();
            }
        }
        
        return monthlyMinutes;
    }

    // 记录学习历史
    public History recordHistory(Long userId, Long lectureId, Long courseId, Integer watchDuration) {
        History history = new History();
        history.setUserId(userId);
        history.setLectureId(lectureId);
        history.setCourseId(courseId);
        history.setWatchDuration(watchDuration);
        history.setCreatedAt(LocalDateTime.now());
        
        historyMapper.insert(history);
        return history;
    }

    // 清除用户学习历史
    public void clearUserHistory(Long userId) {
        historyMapper.deleteByUserId(userId);
    }
}
