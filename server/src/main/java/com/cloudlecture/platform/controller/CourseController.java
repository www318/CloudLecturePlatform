package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.dto.Result;
import com.cloudlecture.platform.entity.Course;
import com.cloudlecture.platform.entity.Enrollment;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.CourseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/courses")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class CourseController {

    @Autowired
    private CourseService courseService;

    @GetMapping
    public Result<List<Course>> getAllCourses() {
        return Result.success(courseService.getAllCourses());
    }

    @GetMapping("/published")
    public Result<List<Course>> getPublishedCourses() {
        return Result.success(courseService.getPublishedCourses());
    }

    @GetMapping("/{id}")
    public Result<Course> getCourseById(@PathVariable Long id) {
        Course course = courseService.getCourseById(id);
        if (course == null) {
            return Result.error("课程不存在");
        }
        return Result.success(course);
    }

    @GetMapping("/{id}/stats")
    public Result<Map<String, Object>> getCourseStats(@PathVariable Long id) {
        return Result.success(courseService.getCourseStats(id));
    }

    @PostMapping("/{id}/enroll")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Enrollment> enrollCourse(@PathVariable Long id, @RequestAttribute("userId") Long userId) {
        return Result.success(courseService.enrollCourse(id, userId));
    }

    @DeleteMapping("/{id}/enroll")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Void> dropCourse(@PathVariable Long id, @RequestAttribute("userId") Long userId) {
        courseService.dropCourse(id, userId);
        return Result.success();
    }

    @GetMapping("/{id}/students")
    @RequiresRole({"admin", "teacher"})
    public Result<List<Enrollment>> getCourseStudents(@PathVariable Long id) {
        return Result.success(courseService.getCourseEnrollments(id));
    }

    @PostMapping
    @RequiresRole({"admin", "teacher"})
    public Result<Course> createCourse(@RequestBody Course course) {
        return Result.success(courseService.createCourse(course));
    }

    @PutMapping("/{id}")
    @RequiresRole({"admin", "teacher"})
    public Result<Course> updateCourse(@PathVariable Long id, @RequestBody Course course, @RequestAttribute("userId") Long userId, @RequestAttribute("role") String role) {
        // 如果是教师，需要验证权限
        if ("teacher".equals(role)) {
            return Result.success(courseService.updateCourseWithAuth(id, course, userId));
        } else {
            return Result.success(courseService.updateCourse(id, course));
        }
    }

    @DeleteMapping("/{id}")
    @RequiresRole({"admin", "teacher"})
    public Result<Void> deleteCourse(@PathVariable Long id, @RequestAttribute("userId") Long userId, @RequestAttribute("role") String role) {
        // 如果是教师，需要验证权限
        if ("teacher".equals(role)) {
            courseService.deleteCourseWithAuth(id, userId);
        } else {
            courseService.deleteCourse(id);
        }
        return Result.success();
    }

    @Autowired
    private com.cloudlecture.platform.mapper.CourseFavoriteMapper courseFavoriteMapper;

    // ==================== 课程分享 ====================

    @PostMapping("/{id}/share")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Map<String, Object>> shareCourse(
            @PathVariable Long id,
            @RequestBody Map<String, Object> data,
            @RequestAttribute("userId") Long userId) {
        
        // 生成分享码
        String shareCode = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        
        Map<String, Object> result = new HashMap<>();
        result.put("shareCode", shareCode);
        result.put("courseId", id);
        result.put("message", "分享码已生成");
        
        return Result.success(result);
    }

    @GetMapping("/share/{shareCode}")
    public Result<Map<String, Object>> getCourseByShareCode(@PathVariable String shareCode) {
        // 根据分享码查找课程（这里简化处理，实际应该查询分享表）
        return Result.success(Map.of("message", "请使用分享码直接访问课程"));
    }

    /**
     * 获取当前用户角色
     * 注意：由于 Java 8 的限制，使用 @RequestAttribute 直接获取角色
     */
    private String getUserRole() {
        return null;  // 角色通过方法参数直接传入
    }
}
