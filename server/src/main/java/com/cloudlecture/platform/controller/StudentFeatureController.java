package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.*;
import com.cloudlecture.platform.mapper.*;
import com.cloudlecture.platform.security.RequiresRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/student")
public class StudentFeatureController {

    @Autowired
    private CourseRatingMapper courseRatingMapper;

    @Autowired
    private CourseFavoriteMapper courseFavoriteMapper;

    @Autowired
    private LearningPlanMapper learningPlanMapper;

    @Autowired
    private DownloadRecordMapper downloadRecordMapper;

    @Autowired
    private StudentMapper studentMapper;

    // ==================== 课程评价/评分 ====================

    @GetMapping("/courses/{courseId}/ratings")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getCourseRatings(@PathVariable Long courseId) {
        List<CourseRating> ratings = courseRatingMapper.findByCourseId(courseId);
        Double avgRating = courseRatingMapper.findAverageRating(courseId);
        
        List<Map<String, Object>> list = new ArrayList<>();
        for (CourseRating r : ratings) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", r.getId());
            item.put("rating", r.getRating());
            item.put("review", r.getReview());
            item.put("createdAt", r.getCreatedAt());
            // 可以扩展：添加用户信息
            list.add(item);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", list.size());
        result.put("averageRating", avgRating != null ? Math.round(avgRating * 10.0) / 10.0 : 0);
        return result;
    }

    @PostMapping("/courses/{courseId}/ratings")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> addCourseRating(
            @PathVariable Long courseId,
            @RequestBody Map<String, Object> data,
            @RequestAttribute("userId") Long userId) {
        
        Integer rating = (Integer) data.get("rating");
        String review = (String) data.get("review");
        
        if (rating == null || rating < 1 || rating > 5) {
            return Map.of("message", "评分必须是1-5星");
        }

        // 检查是否已评分
        CourseRating existing = courseRatingMapper.findByCourseIdAndUserId(courseId, userId);
        if (existing != null) {
            existing.setRating(rating);
            existing.setReview(review);
            courseRatingMapper.update(existing);
            return Map.of("message", "评价已更新", "id", existing.getId());
        }

        CourseRating newRating = new CourseRating();
        newRating.setCourseId(courseId);
        newRating.setUserId(userId);
        newRating.setRating(rating);
        newRating.setReview(review);
        courseRatingMapper.insert(newRating);

        return Map.of("message", "评价成功", "id", newRating.getId());
    }

    // ==================== 课程收藏 ====================

    @GetMapping("/favorites")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getFavorites(@RequestAttribute("userId") Long userId) {
        List<CourseFavorite> favorites = courseFavoriteMapper.findByUserId(userId);
        List<Map<String, Object>> list = new ArrayList<>();
        
        for (CourseFavorite f : favorites) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", f.getId());
            item.put("courseId", f.getCourseId());
            item.put("createdAt", f.getCreatedAt());
            list.add(item);
        }

        return Map.of("list", list, "total", list.size());
    }

    @PostMapping("/courses/{courseId}/favorite")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> addFavorite(
            @PathVariable Long courseId,
            @RequestAttribute("userId") Long userId) {
        
        CourseFavorite existing = courseFavoriteMapper.findByCourseIdAndUserId(courseId, userId);
        if (existing != null) {
            return Map.of("message", "课程已收藏");
        }

        CourseFavorite favorite = new CourseFavorite();
        favorite.setCourseId(courseId);
        favorite.setUserId(userId);
        courseFavoriteMapper.insert(favorite);

        return Map.of("message", "收藏成功", "id", favorite.getId());
    }

    @DeleteMapping("/courses/{courseId}/favorite")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> removeFavorite(
            @PathVariable Long courseId,
            @RequestAttribute("userId") Long userId) {
        
        courseFavoriteMapper.deleteByCourseIdAndUserId(courseId, userId);
        return Map.of("message", "已取消收藏");
    }

    // ==================== 学习计划 ====================

    @GetMapping("/plans")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getLearningPlans(@RequestAttribute("userId") Long userId) {
        List<LearningPlan> plans = learningPlanMapper.findByUserId(userId);
        
        List<Map<String, Object>> list = new ArrayList<>();
        for (LearningPlan p : plans) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", p.getId());
            item.put("title", p.getTitle());
            item.put("description", p.getDescription());
            item.put("targetDate", p.getTargetDate());
            item.put("status", p.getStatus());
            item.put("createdAt", p.getCreatedAt());
            list.add(item);
        }

        return Map.of("list", list, "total", list.size());
    }

    @PostMapping("/plans")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> createLearningPlan(
            @RequestBody Map<String, Object> data,
            @RequestAttribute("userId") Long userId) {
        
        LearningPlan plan = new LearningPlan();
        plan.setUserId(userId);
        plan.setTitle((String) data.get("title"));
        plan.setDescription((String) data.get("description"));
        
        Object targetDateObj = data.get("targetDate");
        if (targetDateObj != null) {
            plan.setTargetDate(java.time.LocalDate.parse((String) targetDateObj));
        }
        
        plan.setStatus((String) data.getOrDefault("status", "pending"));
        learningPlanMapper.insert(plan);

        return Map.of("message", "计划创建成功", "id", plan.getId());
    }

    @PutMapping("/plans/{planId}")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> updateLearningPlan(
            @PathVariable Long planId,
            @RequestBody Map<String, Object> data) {
        
        LearningPlan plan = learningPlanMapper.findById(planId);
        if (plan == null) {
            return Map.of("message", "计划不存在");
        }

        if (data.get("title") != null) {
            plan.setTitle((String) data.get("title"));
        }
        if (data.get("description") != null) {
            plan.setDescription((String) data.get("description"));
        }
        if (data.get("targetDate") != null) {
            plan.setTargetDate(java.time.LocalDate.parse((String) data.get("targetDate")));
        }
        if (data.get("status") != null) {
            plan.setStatus((String) data.get("status"));
        }

        learningPlanMapper.update(plan);
        return Map.of("message", "计划更新成功");
    }

    @DeleteMapping("/plans/{planId}")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> deleteLearningPlan(@PathVariable Long planId) {
        learningPlanMapper.deleteById(planId);
        return Map.of("message", "计划已删除");
    }

    // ==================== 下载记录 ====================

    @GetMapping("/downloads")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getDownloadHistory(
            @RequestAttribute("userId") Long userId,
            @RequestParam(value = "limit", defaultValue = "20") Integer limit) {
        
        List<DownloadRecord> records = downloadRecordMapper.findByUserId(userId, limit);
        
        List<Map<String, Object>> list = new ArrayList<>();
        for (DownloadRecord r : records) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", r.getId());
            item.put("fileType", r.getFileType());
            item.put("fileId", r.getFileId());
            item.put("fileName", r.getFileName());
            item.put("fileUrl", r.getFileUrl());
            item.put("downloadedAt", r.getDownloadedAt());
            list.add(item);
        }

        return Map.of("list", list, "total", list.size());
    }

    @PostMapping("/downloads")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> recordDownload(
            @RequestBody Map<String, Object> data,
            @RequestAttribute("userId") Long userId) {
        
        DownloadRecord record = new DownloadRecord();
        record.setUserId(userId);
        record.setFileType((String) data.getOrDefault("fileType", "unknown"));
        
        Object fileIdObj = data.get("fileId");
        if (fileIdObj != null) {
            record.setFileId(((Number) fileIdObj).longValue());
        } else {
            record.setFileId(0L);
        }
        
        record.setFileName((String) data.getOrDefault("fileName", ""));
        record.setFileUrl((String) data.getOrDefault("fileUrl", ""));
        
        downloadRecordMapper.insert(record);

        return Map.of("message", "记录成功", "id", record.getId());
    }
}
