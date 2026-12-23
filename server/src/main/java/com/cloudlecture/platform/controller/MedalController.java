package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.Medal;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.MedalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/medals")
public class MedalController {

    @Autowired
    private MedalService medalService;

    // 获取我的所有勋章
    @GetMapping("/my")
    @RequiresRole({"student", "teacher"})
    public List<Medal> getMyMedals(@RequestAttribute("userId") Long userId) {
        return medalService.getMedalsByUserId(userId);
    }

    // 获取我的勋章统计
    @GetMapping("/my/stats")
    @RequiresRole({"student", "teacher"})
    public Map<String, Object> getMyMedalStats(@RequestAttribute("userId") Long userId) {
        Map<String, Object> stats = new HashMap<>();
        
        int totalMedals = medalService.getMedalCountByUserId(userId);
        int homeworkMedals = medalService.getMedalCountByUserIdAndType(userId, "homework");
        int lectureMedals = medalService.getMedalCountByUserIdAndType(userId, "lecture");
        int studyMedals = medalService.getMedalCountByUserIdAndType(userId, "study");
        
        stats.put("totalMedals", totalMedals);
        stats.put("homeworkMedals", homeworkMedals);
        stats.put("lectureMedals", lectureMedals);
        stats.put("studyMedals", studyMedals);
        
        return stats;
    }

    // 按类型获取我的勋章
    @GetMapping("/my/type/{type}")
    @RequiresRole({"student", "teacher"})
    public List<Medal> getMyMedalsByType(@RequestAttribute("userId") Long userId, @PathVariable String type) {
        return medalService.getMedalsByUserIdAndType(userId, type);
    }

    // 获取所有勋章（管理员）
    @GetMapping
    @RequiresRole("admin")
    public List<Medal> getAllMedals() {
        return medalService.getAllMedals();
    }

    // 获取某用户的勋章（管理员）
    @GetMapping("/user/{userId}")
    @RequiresRole("admin")
    public List<Medal> getUserMedals(@PathVariable Long userId) {
        return medalService.getMedalsByUserId(userId);
    }

    // 获取某用户的勋章统计（管理员）
    @GetMapping("/user/{userId}/stats")
    @RequiresRole("admin")
    public Map<String, Object> getUserMedalStats(@PathVariable Long userId) {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalMedals", medalService.getMedalCountByUserId(userId));
        stats.put("homeworkMedals", medalService.getMedalCountByUserIdAndType(userId, "homework"));
        stats.put("lectureMedals", medalService.getMedalCountByUserIdAndType(userId, "lecture"));
        stats.put("studyMedals", medalService.getMedalCountByUserIdAndType(userId, "study"));
        return stats;
    }

    // 按类型获取勋章（管理员）
    @GetMapping("/type/{type}")
    @RequiresRole("admin")
    public List<Medal> getMedalsByType(@PathVariable String type) {
        return medalService.getMedalsByType(type);
    }

    // 授予勋章（管理员）
    @PostMapping("/award")
    @RequiresRole("admin")
    public Medal awardMedal(@RequestBody Map<String, Object> request) {
        Long userId = Long.valueOf(request.get("userId").toString());
        String name = (String) request.get("name");
        String icon = (String) request.get("icon");
        String description = (String) request.get("description");
        String type = (String) request.get("type");
        
        if (name == null || icon == null || type == null) {
            throw new RuntimeException("勋章名称、图标和类型不能为空");
        }
        
        return medalService.createMedal(userId, name, icon, description, type);
    }

    // 更新勋章（管理员）
    @PutMapping("/{medalId}")
    @RequiresRole("admin")
    public Medal updateMedal(@PathVariable Long medalId, @RequestBody Map<String, Object> request) {
        String name = (String) request.get("name");
        String icon = (String) request.get("icon");
        String description = (String) request.get("description");
        String type = (String) request.get("type");
        
        return medalService.updateMedal(medalId, name, icon, description, type);
    }

    // 删除勋章（管理员）
    @DeleteMapping("/{medalId}")
    @RequiresRole("admin")
    public Map<String, Object> deleteMedal(@PathVariable Long medalId) {
        medalService.deleteMedal(medalId);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "勋章删除成功");
        return result;
    }

    // 删除用户所有勋章（管理员）
    @DeleteMapping("/user/{userId}")
    @RequiresRole("admin")
    public Map<String, Object> deleteUserMedals(@PathVariable Long userId) {
        medalService.deleteMedalsByUserId(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "用户勋章已清空");
        return result;
    }

    // 检查并授予成就勋章
    @PostMapping("/check-achievements")
    @RequiresRole({"student", "teacher"})
    public Map<String, Object> checkAchievements(
            @RequestAttribute("userId") Long userId,
            @RequestBody Map<String, Object> request) {
        
        int completedHomeworks = Integer.parseInt(request.getOrDefault("completedHomeworks", 0).toString());
        int submittedLectures = Integer.parseInt(request.getOrDefault("submittedLectures", 0).toString());
        int studyHours = Integer.parseInt(request.getOrDefault("studyHours", 0).toString());
        
        medalService.checkAndAwardMedals(userId, completedHomeworks, submittedLectures, studyHours);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "成就检查完成");
        result.put("totalMedals", medalService.getMedalCountByUserId(userId));
        return result;
    }
}
