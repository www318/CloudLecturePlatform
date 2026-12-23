package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.*;
import com.cloudlecture.platform.mapper.*;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.CourseService;
import com.cloudlecture.platform.service.GradeService;
import com.cloudlecture.platform.service.HistoryService;
import com.cloudlecture.platform.service.HomeworkService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/student")
public class StudentController {

    @Autowired
    private CourseService courseService;

    @Autowired
    private HomeworkService homeworkService;

    @Autowired
    private GradeService gradeService;

    @Autowired
    private HistoryService historyService;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private ClassStudentMapper classStudentMapper;

    @Autowired
    private ClassMapper classMapper;

    @Autowired
    private com.cloudlecture.platform.mapper.TeachingClassMapper teachingClassMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private EnrollmentMapper enrollmentMapper;

    @Autowired
    private LectureMapper lectureMapper;

    @GetMapping("/courses")
    @RequiresRole({"admin", "teacher", "student"})
    public List<Enrollment> getMyCourses(@RequestAttribute("userId") Long userId) {
        return courseService.getStudentEnrollments(userId);
    }

    @GetMapping("/classes")
    @RequiresRole({"admin", "teacher", "student"})
    public List<Map<String, Object>> getMyClasses(@RequestAttribute("userId") Long userId) {
        Student student = studentMapper.findByUserId(userId);
        if (student == null) {
            return new ArrayList<>();
        }

        List<ClassStudent> classStudents = classStudentMapper.findByStudentId(student.getId());
        List<Map<String, Object>> result = new ArrayList<>();
        com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();
        com.fasterxml.jackson.core.type.TypeReference<java.util.List<java.util.Map<String, Object>>> typeRef = 
            new com.fasterxml.jackson.core.type.TypeReference<java.util.List<java.util.Map<String, Object>>>() {};

        for (ClassStudent cs : classStudents) {
            com.cloudlecture.platform.entity.Class clazz = teachingClassMapper.findById(cs.getClassId());
            if (clazz != null) {
                Map<String, Object> classInfo = new HashMap<>();
                classInfo.put("id", clazz.getId());
                classInfo.put("name", clazz.getName());
                classInfo.put("description", clazz.getDescription());
                classInfo.put("status", clazz.getStatus());
                classInfo.put("studentCount", clazz.getStudentCount());
                classInfo.put("courseId", clazz.getCourseId());
                classInfo.put("joinedAt", cs.getJoinedAt());
                
                // 获取课程信息
                if (clazz.getCourseId() != null) {
                    Course course = courseService.getCourseById(clazz.getCourseId());
                    if (course != null) {
                        classInfo.put("courseName", course.getName());
                        classInfo.put("courseDescription", course.getDescription());
                    }
                }
                
                // 获取班级讲义
                try {
                    if (clazz.getLectures() != null && !clazz.getLectures().isEmpty()) {
                        classInfo.put("lectures", objectMapper.readValue(clazz.getLectures(), typeRef));
                    } else {
                        classInfo.put("lectures", new java.util.ArrayList<>());
                    }
                } catch (Exception e) {
                    classInfo.put("lectures", new java.util.ArrayList<>());
                }
                
                // 获取班级视频
                try {
                    if (clazz.getVideos() != null && !clazz.getVideos().isEmpty()) {
                        classInfo.put("videos", objectMapper.readValue(clazz.getVideos(), typeRef));
                    } else {
                        classInfo.put("videos", new java.util.ArrayList<>());
                    }
                } catch (Exception e) {
                    classInfo.put("videos", new java.util.ArrayList<>());
                }
                
                // 获取教师信息
                if (clazz.getTeacherId() != null) {
                    Teacher teacher = teacherMapper.findById(clazz.getTeacherId());
                    if (teacher != null) {
                        classInfo.put("teacherName", teacher.getName());
                        classInfo.put("teacherAvatar", teacher.getAvatar());
                    }
                }
                
                result.add(classInfo);
            }
        }

        return result;
    }

    @GetMapping("/homework")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getMyHomework(
            @RequestAttribute("userId") Long userId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer limit) {
        
        List<Submission> submissions = homeworkService.getStudentSubmissions(userId);
        java.util.List<Map<String, Object>> result = new java.util.ArrayList<>();
        
        for (Submission s : submissions) {
            Map<String, Object> item = new java.util.HashMap<>();
            item.put("id", s.getId());
            item.put("homeworkId", s.getHomeworkId());
            item.put("homeworkTitle", s.getHomeworkTitle());
            item.put("courseName", s.getHomeworkDescription());
            item.put("deadline", s.getHomeworkDeadline());
            item.put("status", s.getStatus());
            item.put("submissionContent", s.getContent());
            item.put("fileUrl", s.getFileUrl());
            item.put("score", s.getScore());
            item.put("comment", s.getComment());
            result.add(item);
        }
        
        if (q != null && !q.isEmpty()) {
            final String keyword = q.toLowerCase();
            result = result.stream().filter(i -> 
                ((String) i.getOrDefault("homeworkTitle", "")).toLowerCase().contains(keyword) ||
                ((String) i.getOrDefault("courseName", "")).toLowerCase().contains(keyword)
            ).toList();
        }
        
        if (status != null && !status.isEmpty() && !"all".equals(status)) {
            result = result.stream().filter(i -> status.equals(i.get("status"))).toList();
        }
        
        int total = result.size();
        if (page != null && limit != null && limit > 0) {
            int from = (page - 1) * limit;
            int to = Math.min(from + limit, result.size());
            if (from < result.size()) {
                result = result.subList(from, to);
            }
        }
        
        Map<String, Object> response = new java.util.HashMap<>();
        response.put("list", result);
        response.put("total", total);
        response.put("page", page != null ? page : 1);
        response.put("limit", limit != null ? limit : 10);
        
        return response;
    }

    @GetMapping("/homework/pending")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getPendingHomework(@RequestAttribute("userId") Long userId) {
        java.util.List<Homework> pendingHomework = homeworkService.getPendingHomework(userId);
        
        java.util.List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (Homework h : pendingHomework) {
            Map<String, Object> item = new java.util.HashMap<>();
            item.put("id", h.getId());
            item.put("homeworkId", h.getId());
            item.put("title", h.getTitle());
            item.put("courseId", h.getCourseId());
            item.put("courseName", h.getCourseName());
            item.put("description", h.getDescription());
            item.put("deadline", h.getDeadline());
            item.put("maxScore", h.getMaxScore());
            // 新字段 - 多个附件和图片
            item.put("teacherImageUrls", h.getImageUrls());
            item.put("teacherAttachmentUrls", h.getAttachmentUrls());
            item.put("teacherAttachmentOriginalNames", h.getAttachmentOriginalNames());
            // 兼容旧字段
            item.put("attachmentUrl", h.getAttachmentUrls());
            item.put("attachmentOriginalName", h.getAttachmentOriginalNames());
            item.put("status", "pending");
            item.put("isActive", true);
            result.add(item);
        }
        
        Map<String, Object> response = new java.util.HashMap<>();
        response.put("list", result);
        response.put("total", result.size());
        return response;
    }

    /**
     * 获取学生已提交作业的详细信息，包括提交的内容
     */
    @GetMapping("/homework/submitted")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getSubmittedHomework(@RequestAttribute("userId") Long userId) {
        List<Map<String, Object>> submittedHomework = homeworkService.getStudentSubmittedHomework(userId);

        Map<String, Object> response = new java.util.HashMap<>();
        response.put("list", submittedHomework);
        response.put("total", submittedHomework.size());
        return response;
    }

    @PostMapping("/homework/{homeworkId}/submit")
    @RequiresRole({"admin", "teacher", "student"})
    public Submission submitHomework(@RequestAttribute("userId") Long userId,
                                     @PathVariable Long homeworkId,
                                     @RequestBody Map<String, String> request) {
        String content = request.get("content");
        String fileUrl = request.get("fileUrl");
        String imageUrls = request.get("imageUrls");
        String attachmentUrls = request.get("attachmentUrls");
        String originalAttachmentNames = request.get("originalAttachmentNames");
        return homeworkService.submitHomework(homeworkId, userId, content, fileUrl, imageUrls, attachmentUrls, originalAttachmentNames);
    }

    @GetMapping("/grades")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getMyGrades(@RequestAttribute("userId") Long userId) {
        List<Grade> grades = gradeService.getStudentGrades(userId);
        Map<String, Object> stats = gradeService.getStudentGradeStats(userId);
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("grades", grades);
        result.put("stats", stats);
        return result;
    }

    @GetMapping("/grades/list")
    @RequiresRole({"admin", "teacher", "student"})
    public List<Grade> getMyGradesList(@RequestAttribute("userId") Long userId) {
        return gradeService.getStudentGrades(userId);
    }

    @GetMapping("/progress")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getMyProgress(@RequestAttribute("userId") Long userId) {
        List<Enrollment> enrollments = courseService.getStudentEnrollments(userId);
        Map<String, Object> gradeStats = gradeService.getStudentGradeStats(userId);
        
        // 计算已完成课程数（有成绩且平均分>=60分的课程）
        int completedCourses = 0;
        if (gradeStats != null && gradeStats.containsKey("averageScore")) {
            Double avgScore = (Double) gradeStats.get("averageScore");
            if (avgScore != null && avgScore >= 60.0) {
                // 根据成绩完成情况计算，这里简化为基于平均分判断
                completedCourses = Math.min(enrollments.size(), (int) (avgScore / 100.0 * enrollments.size()));
            }
        }
        
        // 获取学习时长（从观看历史计算）
        double studyHours = historyService.getTotalStudyHours(userId);
        int studyMinutes = historyService.getTotalStudyMinutes(userId);
        int todayMinutes = historyService.getTodayStudyMinutes(userId);
        int weeklyMinutes = historyService.getWeeklyStudyMinutes(userId);

        Map<String, Object> progressData = new java.util.HashMap<>();
        progressData.put("totalCourses", enrollments.size());
        progressData.put("completedCourses", completedCourses);
        progressData.put("averageGrade", gradeStats.getOrDefault("averageScore", 0.0));
        progressData.put("studyHours", Math.round(studyHours * 10.0) / 10.0); // 保留1位小数
        progressData.put("studyMinutes", studyMinutes);
        progressData.put("todayMinutes", todayMinutes);
        progressData.put("weeklyMinutes", weeklyMinutes);
        progressData.put("completionRate", enrollments.size() > 0 ? 
            Math.round((double) completedCourses / enrollments.size() * 100.0) : 0);

        return progressData;
    }
}
