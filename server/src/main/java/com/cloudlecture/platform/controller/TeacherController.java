package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.*;
import com.cloudlecture.platform.mapper.*;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/teacher")
@RequiresRole({"admin", "teacher"})
public class TeacherController {

    @Autowired
    private CourseService courseService;
    @Autowired
    private HomeworkService homeworkService;
    @Autowired
    private GradeService gradeService;
    @Autowired
    private WebSocketService webSocketService;
    @Autowired
    private StudentMapper studentMapper;
    @Autowired
    private CourseMapper courseMapper;
    @Autowired
    private TeacherMapper teacherMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private ClassMapper classMapper;
    @Autowired
    private EnrollmentMapper enrollmentMapper;
    @Autowired
    private ClassStudentMapper classStudentMapper;
    @Autowired
    private LectureMapper lectureMapper;
    @Autowired
    private HomeworkMapper homeworkMapper;
    @Autowired
    private SubmissionMapper submissionMapper;

    // ========== 课程管理 ==========
    
    @GetMapping("/courses")
    public List<Course> getMyCourses(@RequestAttribute("userId") Long userId) {
        return courseService.getTeacherCourses(userId);
    }

    @PostMapping("/courses")
    public Course createCourse(@RequestBody Course course, @RequestAttribute("userId") Long userId) {
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null) {
            throw new RuntimeException("教师不存在");
        }
        course.setTeacherId(teacher.getId());
        course.setStatus("draft");
        courseMapper.insert(course);
        return course;
    }

    @PutMapping("/courses/{courseId}")
    public Course updateCourse(@PathVariable Long courseId, @RequestBody Course course, @RequestAttribute("userId") Long userId) {
        return courseService.updateCourseWithAuth(courseId, course, userId);
    }

    @DeleteMapping("/courses/{courseId}")
    public Map<String, Object> deleteCourse(@PathVariable Long courseId, @RequestAttribute("userId") Long userId) {
        courseService.deleteCourseWithAuth(courseId, userId);
        return Map.of("message", "删除成功", "success", true);
    }

    @PostMapping("/courses/{courseId}/publish")
    public Map<String, Object> publishCourse(@PathVariable Long courseId, @RequestAttribute("userId") Long userId) {
        Course course = courseMapper.findById(courseId);
        if (course == null) throw new RuntimeException("课程不存在");
        course.setStatus("published");
        courseMapper.update(course);
        return Map.of("message", "发布成功", "success", true);
    }

    @PostMapping("/courses/{courseId}/unpublish")
    public Map<String, Object> unpublishCourse(@PathVariable Long courseId, @RequestAttribute("userId") Long userId) {
        Course course = courseMapper.findById(courseId);
        if (course == null) throw new RuntimeException("课程不存在");
        course.setStatus("draft");
        courseMapper.update(course);
        return Map.of("message", "下架成功", "success", true);
    }

    // ========== 班级管理 ==========

    @GetMapping("/classes")
    public List<Clazz> getMyClasses(@RequestAttribute("userId") Long userId) {
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null) {
            return List.of();
        }
        return classMapper.findByTeacherId(teacher.getId());
    }

    @PostMapping("/classes")
    public Clazz createClass(@RequestBody Clazz clazz, @RequestAttribute("userId") Long userId) {
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null) {
            throw new RuntimeException("教师不存在");
        }
        clazz.setTeacherId(teacher.getId());
        clazz.setStatus("active");
        clazz.setStudentCount(0);
        classMapper.insert(clazz);
        return clazz;
    }

    @PutMapping("/classes/{classId}")
    public Clazz updateClass(@PathVariable Long classId, @RequestBody Clazz clazz, @RequestAttribute("userId") Long userId) {
        Clazz existing = classMapper.findById(classId);
        if (existing == null) {
            throw new RuntimeException("班级不存在");
        }
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null || !existing.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限修改此班级");
        }
        clazz.setId(classId);
        classMapper.update(clazz);
        return classMapper.findById(classId);
    }

    @DeleteMapping("/classes/{classId}")
    public Map<String, Object> deleteClass(@PathVariable Long classId, @RequestAttribute("userId") Long userId) {
        Clazz existing = classMapper.findById(classId);
        if (existing == null) {
            throw new RuntimeException("班级不存在");
        }
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null || !existing.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限删除此班级");
        }
        classMapper.deleteById(classId);
        return Map.of("message", "删除成功", "success", true);
    }

    // ========== 班级学生管理 ==========

    @GetMapping("/classes/{classId}/students")
    public List<ClassStudent> getClassStudents(@PathVariable Long classId, @RequestAttribute("userId") Long userId) {
        // 验证教师权限
        Clazz clazz = classMapper.findById(classId);
        if (clazz == null) {
            throw new RuntimeException("班级不存在");
        }
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null || !clazz.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限查看此班级的学生");
        }
        return classStudentMapper.findByClassId(classId);
    }

    @PostMapping("/classes/{classId}/students/{studentId}")
    public ClassStudent addStudentToClass(
            @PathVariable Long classId, 
            @PathVariable Long studentId,
            @RequestAttribute("userId") Long userId) {
        // 验证教师权限
        Clazz clazz = classMapper.findById(classId);
        if (clazz == null) {
            throw new RuntimeException("班级不存在");
        }
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null || !clazz.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限管理此班级");
        }
        
        // 验证学生存在
        Student student = studentMapper.findById(studentId);
        if (student == null) {
            throw new RuntimeException("学生不存在");
        }
        
        // 检查是否已在班级中
        ClassStudent existing = classStudentMapper.findByClassIdAndStudentId(classId, studentId);
        if (existing != null) {
            throw new RuntimeException("该学生已在班级中");
        }
        
        // 创建班级学生关联
        ClassStudent classStudent = new ClassStudent(classId, studentId);
        classStudent.setStatus("active");
        classStudentMapper.insert(classStudent);
        
        // 更新班级学生数
        int studentCount = classStudentMapper.countByClassId(classId);
        clazz.setStudentCount(studentCount);
        classMapper.update(clazz);
        
        return classStudent;
    }

    @DeleteMapping("/classes/{classId}/students/{studentId}")
    public Map<String, Object> removeStudentFromClass(
            @PathVariable Long classId, 
            @PathVariable Long studentId,
            @RequestAttribute("userId") Long userId) {
        // 验证教师权限
        Clazz clazz = classMapper.findById(classId);
        if (clazz == null) {
            throw new RuntimeException("班级不存在");
        }
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null || !clazz.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限管理此班级");
        }
        
        // 查找并删除关联
        ClassStudent classStudent = classStudentMapper.findByClassIdAndStudentId(classId, studentId);
        if (classStudent == null) {
            throw new RuntimeException("该学生不在班级中");
        }
        
        classStudentMapper.deleteById(classStudent.getId());
        
        // 更新班级学生数
        int studentCount = classStudentMapper.countByClassId(classId);
        clazz.setStudentCount(studentCount);
        classMapper.update(clazz);
        
        return Map.of("message", "学生已从班级中移除", "success", true);
    }

    @PostMapping("/classes/{classId}/students/import")
    public Map<String, Object> importStudentsToClass(
            @PathVariable Long classId,
            @RequestBody Map<String, Object> request,
            @RequestAttribute("userId") Long userId) {
        // 验证教师权限
        Clazz clazz = classMapper.findById(classId);
        if (clazz == null) {
            throw new RuntimeException("班级不存在");
        }
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null || !clazz.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限管理此班级");
        }

        @SuppressWarnings("unchecked")
        List<String> usernames = (List<String>) request.get("usernames");
        if (usernames == null || usernames.isEmpty()) {
            throw new RuntimeException("请提供学生用户名列表");
        }

        Map<String, Object> result = new HashMap<>();
        int successCount = 0;
        int failCount = 0;
        List<String> errors = new ArrayList<>();

        for (String username : usernames) {
            try {
                // 查找学生记录
                Student student = studentMapper.findByUsername(username.trim());
                if (student == null) {
                    failCount++;
                    errors.add("学生不存在: " + username);
                    continue;
                }

                // 检查是否已在班级中
                ClassStudent existing = classStudentMapper.findByClassIdAndStudentId(classId, student.getId());
                if (existing != null) {
                    failCount++;
                    errors.add("学生已在班级中: " + username);
                    continue;
                }

                // 添加到班级
                ClassStudent classStudent = new ClassStudent(classId, student.getId());
                classStudent.setStatus("active");
                classStudentMapper.insert(classStudent);
                successCount++;

            } catch (Exception e) {
                failCount++;
                errors.add("处理失败 " + username + ": " + e.getMessage());
            }
        }

        // 更新班级学生数
        int studentCount = classStudentMapper.countByClassId(classId);
        clazz.setStudentCount(studentCount);
        classMapper.update(clazz);

        result.put("successCount", successCount);
        result.put("failCount", failCount);
        result.put("errors", errors);
        result.put("message", String.format("导入完成：成功 %d 人，失败 %d 人", successCount, failCount));
        result.put("success", true);

        return result;
    }

    // ========== 课程学生管理 ==========

    @GetMapping("/courses/{courseId}/enrollments")
    public List<Enrollment> getCourseEnrollments(@PathVariable Long courseId, @RequestAttribute("userId") Long userId) {
        // 验证教师权限
        Course course = courseMapper.findById(courseId);
        if (course == null) {
            throw new RuntimeException("课程不存在");
        }
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null || !course.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限查看此课程的学生");
        }
        return courseService.getCourseEnrollments(courseId);
    }

    @PostMapping("/courses/{courseId}/students/{studentId}")
    public Enrollment addStudentToCourse(
            @PathVariable Long courseId, 
            @PathVariable Long studentId,
            @RequestAttribute("userId") Long userId) {
        // 验证教师权限
        Course course = courseMapper.findById(courseId);
        if (course == null) {
            throw new RuntimeException("课程不存在");
        }
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null || !course.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限管理此课程");
        }
        
        // 验证学生存在
        Student student = studentMapper.findById(studentId);
        if (student == null) {
            throw new RuntimeException("学生不存在");
        }
        
        // 检查是否已选
        Enrollment existing = enrollmentMapper.findByCourseIdAndStudentId(courseId, studentId);
        if (existing != null) {
            throw new RuntimeException("该学生已在课程中");
        }
        
        // 创建选课记录
        Enrollment enrollment = new Enrollment(courseId, studentId);
        enrollment.setEnrolledAt(java.time.LocalDateTime.now());
        enrollmentMapper.insert(enrollment);
        
        return enrollment;
    }

    @DeleteMapping("/courses/{courseId}/students/{studentId}")
    public Map<String, Object> removeStudentFromCourse(
            @PathVariable Long courseId, 
            @PathVariable Long studentId,
            @RequestAttribute("userId") Long userId) {
        // 验证教师权限
        Course course = courseMapper.findById(courseId);
        if (course == null) {
            throw new RuntimeException("课程不存在");
        }
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null || !course.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限管理此课程");
        }
        
        // 查找并删除选课记录
        Enrollment enrollment = enrollmentMapper.findByCourseIdAndStudentId(courseId, studentId);
        if (enrollment == null) {
            throw new RuntimeException("该学生不在课程中");
        }
        
        enrollmentMapper.deleteById(enrollment.getId());
        
        return Map.of("message", "学生已从课程中移除", "success", true);
    }

    @PostMapping("/courses/{courseId}/students/import")
    public Map<String, Object> importStudentsToCourse(
            @PathVariable Long courseId,
            @RequestBody Map<String, Object> request,
            @RequestAttribute("userId") Long userId) {
        // 验证教师权限
        Course course = courseMapper.findById(courseId);
        if (course == null) {
            throw new RuntimeException("课程不存在");
        }
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null || !course.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限管理此课程");
        }

        @SuppressWarnings("unchecked")
        List<String> usernames = (List<String>) request.get("usernames");
        if (usernames == null || usernames.isEmpty()) {
            throw new RuntimeException("请提供学生用户名列表");
        }

        Map<String, Object> result = new HashMap<>();
        int successCount = 0;
        int failCount = 0;
        List<String> errors = new ArrayList<>();

        for (String username : usernames) {
            try {
                // 查找学生记录
                Student student = studentMapper.findByUsername(username.trim());
                if (student == null) {
                    failCount++;
                    errors.add("学生不存在: " + username);
                    continue;
                }

                // 检查是否已在课程中
                Enrollment existing = enrollmentMapper.findByCourseIdAndStudentId(courseId, student.getId());
                if (existing != null) {
                    failCount++;
                    errors.add("学生已在课程中: " + username);
                    continue;
                }

                // 添加到课程
                Enrollment enrollment = new Enrollment(courseId, student.getId());
                enrollment.setStatus("active");
                enrollment.setEnrolledAt(java.time.LocalDateTime.now());
                enrollmentMapper.insert(enrollment);
                successCount++;

            } catch (Exception e) {
                failCount++;
                errors.add("处理失败 " + username + ": " + e.getMessage());
            }
        }

        result.put("successCount", successCount);
        result.put("failCount", failCount);
        result.put("errors", errors);
        result.put("message", String.format("导入完成：成功 %d 人，失败 %d 人", successCount, failCount));
        result.put("success", true);

        return result;
    }

    @GetMapping("/stats")
    public Map<String, Object> getStats(@RequestAttribute("userId") Long userId) {
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null) {
            return Map.of("totalCourses", 0, "totalClasses", 0, "totalStudents", 0);
        }
        
        List<Course> courses = courseService.getTeacherCourses(userId);
        List<Clazz> classes = classMapper.findByTeacherId(teacher.getId());
        
        int totalStudents = 0;
        for (Course course : courses) {
            totalStudents += courseService.getCourseEnrollments(course.getId()).size();
        }
        
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalCourses", courses.size());
        stats.put("totalClasses", classes.size());
        stats.put("totalStudents", totalStudents);
        return stats;
    }

    // ========== 作业管理 ==========

    @GetMapping("/courses/{courseId}/homework")
    public List<Homework> getCourseHomework(
            @PathVariable Long courseId,
            @RequestAttribute("userId") Long userId) {
        // 验证教师权限
        Course course = courseMapper.findById(courseId);
        if (course == null) {
            throw new RuntimeException("课程不存在");
        }
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null || !course.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限查看此课程的作业");
        }
        
        return homeworkService.getCourseHomework(courseId);
    }

    @GetMapping("/pending-grading")
    public List<Map<String, Object>> getPendingGradingSubmissions(@RequestAttribute("userId") Long userId) {
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null) {
            return new ArrayList<>();
        }
        
        // 获取教师的所有课程
        List<Course> courses = courseService.getTeacherCourses(userId);
        List<Map<String, Object>> pendingSubmissions = new ArrayList<>();
        
        // 遍历所有课程获取待批改的提交
        for (Course course : courses) {
            List<Homework> homeworks = homeworkService.getCourseHomework(course.getId());
            for (Homework homework : homeworks) {
                List<Submission> submissions = homeworkService.getHomeworkSubmissions(homework.getId());
                for (Submission submission : submissions) {
                    // 只返回未批改的
                    if (submission.getScore() == null) {
                        Map<String, Object> submissionData = new HashMap<>();
                        submissionData.put("id", submission.getId());
                        submissionData.put("homeworkId", homework.getId());
                        submissionData.put("homeworkTitle", homework.getTitle());
                        submissionData.put("courseId", course.getId());
                        submissionData.put("courseName", course.getName());
                        submissionData.put("studentId", submission.getStudentId());
                        submissionData.put("studentName", submission.getStudentName());
                        submissionData.put("content", submission.getContent());
                        submissionData.put("fileUrl", submission.getFileUrl());
                        submissionData.put("submittedAt", submission.getSubmittedAt());
                        pendingSubmissions.add(submissionData);
                    }
                }
            }
        }
        
        return pendingSubmissions;
    }

    // ========== 作业提交查询 ==========

    @GetMapping("/recent-submissions")
    public List<Map<String, Object>> getRecentSubmissions(@RequestAttribute("userId") Long userId) {
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null) {
            return new ArrayList<>();
        }
        
        // 获取教师的所有课程
        List<Course> courses = courseService.getTeacherCourses(userId);
        List<Map<String, Object>> recentSubmissions = new ArrayList<>();
        
        // 遍历所有课程获取提交
        for (Course course : courses) {
            List<Homework> homeworks = homeworkService.getCourseHomework(course.getId());
            for (Homework homework : homeworks) {
                List<Submission> submissions = homeworkService.getHomeworkSubmissions(homework.getId());
                for (Submission submission : submissions) {
                    Map<String, Object> submissionData = new HashMap<>();
                    submissionData.put("id", submission.getId());
                    submissionData.put("homeworkId", homework.getId());
                    submissionData.put("homeworkTitle", homework.getTitle());
                    submissionData.put("courseId", course.getId());
                    submissionData.put("courseName", course.getName());
                    submissionData.put("studentId", submission.getStudentId());
                    submissionData.put("studentName", submission.getStudentName());
                    submissionData.put("content", submission.getContent());
                    submissionData.put("submittedAt", submission.getSubmittedAt());
                    submissionData.put("status", submission.getStatus());
                    submissionData.put("score", submission.getScore());
                    recentSubmissions.add(submissionData);
                }
            }
        }
        
        // 按提交时间排序，只返回最近的20条
        recentSubmissions.sort((a, b) -> {
            Object timeA = a.get("submittedAt");
            Object timeB = b.get("submittedAt");
            if (timeA == null || timeB == null) return 0;
            String timeAStr = timeA instanceof java.time.LocalDateTime ? timeA.toString() : String.valueOf(timeA);
            String timeBStr = timeB instanceof java.time.LocalDateTime ? timeB.toString() : String.valueOf(timeB);
            return timeBStr.compareTo(timeAStr);
        });
        
        return recentSubmissions.subList(0, Math.min(20, recentSubmissions.size()));
    }

    // ========== 课程统计 ==========

    @GetMapping("/courses/{courseId}/stats")
    public Map<String, Object> getCourseStats(@PathVariable Long courseId, @RequestAttribute("userId") Long userId) {
        // 验证教师权限
        Course course = courseMapper.findById(courseId);
        if (course == null) {
            throw new RuntimeException("课程不存在");
        }
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher == null || !course.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限查看此课程");
        }

        Map<String, Object> stats = new HashMap<>();

        // 课程基本信息
        stats.put("courseId", course.getId());
        stats.put("courseName", course.getName());

        // 学生数量
        List<Enrollment> enrollments = enrollmentMapper.findByCourseId(courseId);
        stats.put("studentCount", enrollments.size());

        // 讲义数量
        List<Lecture> lectures = lectureMapper.findByCourseId(courseId);
        stats.put("lectureCount", lectures.size());

        // 作业统计
        List<Homework> homeworks = homeworkMapper.findByCourseId(courseId);
        int totalHomework = homeworks.size();
        stats.put("homeworkCount", totalHomework);

        // 计算提交率
        int totalSubmissions = 0;
        int submittedCount = 0;
        int gradedCount = 0;
        double totalScore = 0;
        int scoreCount = 0;

        for (Homework hw : homeworks) {
            List<Submission> submissions = submissionMapper.findByHomeworkId(hw.getId());
            totalSubmissions += submissions.size();
            for (Submission s : submissions) {
                if (s.getStatus() != null) {
                    submittedCount++;
                    if ("graded".equals(s.getStatus())) {
                        gradedCount++;
                        if (s.getScore() != null) {
                            totalScore += s.getScore().doubleValue();
                            scoreCount++;
                        }
                    }
                }
            }
        }

        stats.put("totalSubmissions", totalSubmissions);
        stats.put("submittedCount", submittedCount);
        stats.put("gradedCount", gradedCount);

        // 提交率 = 已提交数 / (学生数 * 作业数)
        double submissionRate = (enrollments.size() * totalHomework) > 0 
            ? (double) submittedCount / (enrollments.size() * totalHomework) * 100 
            : 0;
        stats.put("submissionRate", Math.round(submissionRate * 10) / 10.0);

        // 批改率 = 已批改数 / 已提交数
        double gradingRate = submittedCount > 0 
            ? (double) gradedCount / submittedCount * 100 
            : 0;
        stats.put("gradingRate", Math.round(gradingRate * 10) / 10.0);

        // 平均分
        double avgScore = scoreCount > 0 ? totalScore / scoreCount : 0;
        stats.put("averageScore", Math.round(avgScore * 10) / 10.0);

        // 成绩分布
        Map<String, Integer> scoreDistribution = new HashMap<>();
        scoreDistribution.put("excellent", 0);  // 90+
        scoreDistribution.put("good", 0);      // 80-89
        scoreDistribution.put("medium", 0);   // 60-79
        scoreDistribution.put("poor", 0);     // <60

        for (Homework hw : homeworks) {
            List<Submission> submissions = submissionMapper.findByHomeworkId(hw.getId());
            for (Submission s : submissions) {
                if (s.getScore() != null) {
                    int score = s.getScore().intValue();
                    if (score >= 90) scoreDistribution.put("excellent", scoreDistribution.get("excellent") + 1);
                    else if (score >= 80) scoreDistribution.put("good", scoreDistribution.get("good") + 1);
                    else if (score >= 60) scoreDistribution.put("medium", scoreDistribution.get("medium") + 1);
                    else scoreDistribution.put("poor", scoreDistribution.get("poor") + 1);
                }
            }
        }
        stats.put("scoreDistribution", scoreDistribution);

        return stats;
    }
}
