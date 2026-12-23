package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.RecommendationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/recommend")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class RecommendationController {

    @Autowired
    private RecommendationService recommendationService;

    /**
     * 获取课程推荐
     */
    @GetMapping("/courses")
    @RequiresRole({"student", "admin", "teacher"})
    public Map<String, Object> recommendCourses(
            @RequestAttribute("userId") Long userId,
            @RequestParam(defaultValue = "5") int limit) {
        
        var courses = recommendationService.recommendCourses(userId, limit);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "success");
        response.put("data", courses);
        
        return response;
    }

    /**
     * 获取讲义推荐
     */
    @GetMapping("/lectures")
    @RequiresRole({"student", "admin", "teacher"})
    public Map<String, Object> recommendLectures(
            @RequestAttribute("userId") Long userId,
            @RequestParam(defaultValue = "5") int limit) {
        
        var lectures = recommendationService.recommendLectures(userId, limit);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "success");
        response.put("data", lectures);
        
        return response;
    }

    /**
     * 获取待完成作业推荐
     */
    @GetMapping("/homework")
    @RequiresRole({"student", "admin", "teacher"})
    public Map<String, Object> recommendHomework(@RequestAttribute("userId") Long userId) {
        
        var homework = recommendationService.recommendHomework(userId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "success");
        response.put("data", homework);
        
        return response;
    }

    /**
     * 获取每日学习推荐
     */
    @GetMapping("/daily")
    @RequiresRole({"student", "admin", "teacher"})
    public Map<String, Object> getDailyRecommendation(@RequestAttribute("userId") Long userId) {
        
        var daily = recommendationService.getDailyRecommendation(userId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "success");
        response.put("data", daily);
        
        return response;
    }
}
