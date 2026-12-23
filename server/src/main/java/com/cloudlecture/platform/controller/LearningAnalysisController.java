package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.LearningAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/learning")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class LearningAnalysisController {

    @Autowired
    private LearningAnalysisService learningAnalysisService;

    /**
     * 获取学生学习概览
     */
    @GetMapping("/overview")
    @RequiresRole({"student", "admin", "teacher"})
    public Map<String, Object> getOverview(@RequestAttribute("userId") Long userId) {
        Map<String, Object> overview = learningAnalysisService.getStudentOverview(userId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "success");
        response.put("data", overview);
        
        return response;
    }

    /**
     * 获取学习趋势
     */
    @GetMapping("/trend")
    @RequiresRole({"student", "admin", "teacher"})
    public Map<String, Object> getTrend(@RequestAttribute("userId") Long userId) {
        Map<String, Object> trend = learningAnalysisService.getLearningTrend(userId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "success");
        response.put("data", trend);
        
        return response;
    }

    /**
     * 获取学习行为分析
     */
    @GetMapping("/behavior")
    @RequiresRole({"student", "admin", "teacher"})
    public Map<String, Object> getBehavior(@RequestAttribute("userId") Long userId) {
        Map<String, Object> behavior = learningAnalysisService.getLearningBehavior(userId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "success");
        response.put("data", behavior);
        
        return response;
    }

    /**
     * 生成学情分析报告
     */
    @GetMapping("/report")
    @RequiresRole({"student", "admin", "teacher"})
    public Map<String, Object> generateReport(@RequestAttribute("userId") Long userId) {
        Map<String, Object> report = learningAnalysisService.generateReport(userId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "success");
        response.put("data", report);
        
        return response;
    }

    /**
     * 获取班级学情统计（教师用）
     */
    @GetMapping("/course/{courseId}/stats")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> getCourseStats(@PathVariable Long courseId) {
        Map<String, Object> stats = learningAnalysisService.getClassStatistics(courseId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "success");
        response.put("data", stats);
        
        return response;
    }
}
