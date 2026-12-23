package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.Medal;
import com.cloudlecture.platform.mapper.MedalMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class MedalService {

    @Autowired
    private MedalMapper medalMapper;

    @Autowired
    private WebSocketService webSocketService;

    public Medal getMedalById(Long id) {
        return medalMapper.findById(id);
    }

    public List<Medal> getMedalsByUserId(Long userId) {
        return medalMapper.findByUserId(userId);
    }

    public List<Medal> getMedalsByUserIdAndType(Long userId, String type) {
        return medalMapper.findByUserIdAndType(userId, type);
    }

    public List<Medal> getAllMedals() {
        return medalMapper.findAll();
    }

    public List<Medal> getMedalsByType(String type) {
        return medalMapper.findByType(type);
    }

    @Transactional
    public Medal createMedal(Long userId, String name, String icon, String description, String type) {
        Medal medal = new Medal();
        medal.setUserId(userId);
        medal.setName(name);
        medal.setIcon(icon);
        medal.setDescription(description);
        medal.setType(type);
        medal.setCreatedAt(LocalDateTime.now());
        
        medalMapper.insert(medal);
        
        // 发送勋章获得通知
        webSocketService.sendNotification(userId, "MEDAL_EARNED", 
            "恭喜！您获得了新勋章：" + name, 
            "您获得了 '" + name + "' 勋章！");
        
        return medal;
    }

    @Transactional
    public Medal updateMedal(Long medalId, String name, String icon, String description, String type) {
        Medal medal = medalMapper.findById(medalId);
        if (medal == null) {
            throw new RuntimeException("勋章不存在");
        }
        
        if (name != null) medal.setName(name);
        if (icon != null) medal.setIcon(icon);
        if (description != null) medal.setDescription(description);
        if (type != null) medal.setType(type);
        
        medalMapper.update(medal);
        return medal;
    }

    @Transactional
    public void deleteMedal(Long medalId) {
        Medal medal = medalMapper.findById(medalId);
        if (medal == null) {
            throw new RuntimeException("勋章不存在");
        }
        medalMapper.deleteById(medalId);
    }

    @Transactional
    public void deleteMedalsByUserId(Long userId) {
        medalMapper.deleteByUserId(userId);
    }

    public int getMedalCountByUserId(Long userId) {
        return medalMapper.countByUserId(userId);
    }

    public int getMedalCountByUserIdAndType(Long userId, String type) {
        return medalMapper.countByUserIdAndType(userId, type);
    }

    // 成就检查方法 - 自动根据用户行为授予勋章
    @Transactional
    public void checkAndAwardMedals(Long userId, int completedHomeworks, int submittedLectures, int studyHours) {
        // 作业成就勋章
        if (completedHomeworks >= 1) {
            awardMedalIfNotExists(userId, "初次提交", "📝", "完成首次作业提交", "homework");
        }
        if (completedHomeworks >= 10) {
            awardMedalIfNotExists(userId, "作业达人", "📚", "累计完成10次作业", "homework");
        }
        if (completedHomeworks >= 50) {
            awardMedalIfNotExists(userId, "学霸", "🎓", "累计完成50次作业", "homework");
        }
        
        // 讲义成就勋章
        if (submittedLectures >= 1) {
            awardMedalIfNotExists(userId, "初次分享", "📖", "上传首个讲义", "lecture");
        }
        if (submittedLectures >= 10) {
            awardMedalIfNotExists(userId, "知识分享者", "📤", "累计上传10个讲义", "lecture");
        }
        if (submittedLectures >= 50) {
            awardMedalIfNotExists(userId, "知识大使", "🏆", "累计上传50个讲义", "lecture");
        }
        
        // 学习时长勋章
        if (studyHours >= 10) {
            awardMedalIfNotExists(userId, "勤奋学子", "⏰", "累计学习10小时", "study");
        }
        if (studyHours >= 100) {
            awardMedalIfNotExists(userId, "学习之星", "⭐", "累计学习100小时", "study");
        }
        if (studyHours >= 500) {
            awardMedalIfNotExists(userId, "学习大师", "👑", "累计学习500小时", "study");
        }
    }

    private void awardMedalIfNotExists(Long userId, String name, String icon, String description, String type) {
        List<Medal> existingMedals = medalMapper.findByUserId(userId);
        boolean exists = existingMedals.stream()
            .anyMatch(m -> m.getName().equals(name));
        
        if (!exists) {
            createMedal(userId, name, icon, description, type);
        }
    }
}
