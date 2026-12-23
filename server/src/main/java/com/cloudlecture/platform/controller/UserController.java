package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.config.CurrentUser;
import com.cloudlecture.platform.dto.ChangePasswordRequest;
import com.cloudlecture.platform.entity.*;
import com.cloudlecture.platform.mapper.*;
import com.cloudlecture.platform.security.RequiresRole;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private AdminMapper adminMapper;

    @Autowired
    private MedalMapper medalMapper;

    @Autowired
    private LoginDeviceMapper loginDeviceMapper;

    @Autowired
    private SubmissionMapper submissionMapper;

    @Autowired
    private EnrollmentMapper enrollmentMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping("/profile")
    @RequiresRole({"admin", "teacher", "student"})
    public ResponseEntity<Map<String, Object>> getUserProfile(@CurrentUser Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        Map<String, Object> response = new HashMap<>();
        response.put("id", user.getId());
        response.put("username", user.getUsername());
        response.put("role", user.getRole());

        if ("student".equals(user.getRole())) {
            Student student = studentMapper.findByUserId(userId);
            if (student != null) {
                response.put("name", student.getName());
                response.put("avatar", student.getAvatar());
                response.put("level", student.getLevel());
            }
        } else if ("teacher".equals(user.getRole())) {
            Teacher teacher = teacherMapper.findByUserId(userId);
            if (teacher != null) {
                response.put("name", teacher.getName());
                response.put("avatar", teacher.getAvatar());
                response.put("level", teacher.getLevel());
                response.put("teacherId", teacher.getTeacherId());
                response.put("field", teacher.getField());
                response.put("email", teacher.getEmail());
                response.put("bio", teacher.getBio());
            }
        } else if ("admin".equals(user.getRole())) {
            Admin admin = adminMapper.findByUserId(userId);
            if (admin != null) {
                response.put("name", admin.getName());
                response.put("avatar", admin.getAvatar());
                response.put("level", admin.getLevel());
            }
        }
        return ResponseEntity.ok(response);
    }

    @PutMapping("/profile")
    @RequiresRole({"admin", "teacher", "student"})
    public ResponseEntity<Map<String, Object>> updateUserProfile(
            @CurrentUser Long userId,
            @RequestBody Map<String, Object> request) {
        String name = (String) request.get("name");
        String avatar = (String) request.get("avatar");

        User currentUser = userMapper.findById(userId);
        if (currentUser == null) {
            return ResponseEntity.notFound().build();
        }
        
        String field = (String) request.get("field");
        String email = (String) request.get("email");
        
        if ("student".equals(currentUser.getRole())) {
            Student student = studentMapper.findByUserId(userId);
            if (student != null) {
                if (name != null) student.setName(name);
                if (avatar != null) student.setAvatar(avatar);
                studentMapper.update(student);
            }
        } else if ("teacher".equals(currentUser.getRole())) {
            Teacher teacher = teacherMapper.findByUserId(userId);
            if (teacher != null) {
                if (name != null) teacher.setName(name);
                if (avatar != null) teacher.setAvatar(avatar);
                if (field != null) teacher.setField(field);
                if (email != null) teacher.setEmail(email);
                teacherMapper.update(teacher);
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("message", "更新成功");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/devices")
    @RequiresRole({"admin", "teacher", "student"})
    public ResponseEntity<List<Map<String, Object>>> getLoginDevices(@CurrentUser Long userId) {
        System.out.println("=== getLoginDevices called, userId: " + userId);
        
        // 从数据库查询用户的登录设备
        List<LoginDevice> deviceList = loginDeviceMapper.findByUserId(userId);
        System.out.println("Found devices: " + (deviceList != null ? deviceList.size() : "null"));
        
        // 转换为响应格式
        List<Map<String, Object>> devices = deviceList.stream().map(device -> {
            Map<String, Object> deviceMap = new HashMap<>();
            deviceMap.put("id", device.getId());
            deviceMap.put("deviceName", device.getDeviceName());
            deviceMap.put("deviceToken", device.getDeviceToken());
            deviceMap.put("lastLogin", device.getLastActive());
            deviceMap.put("isCurrent", device.getIsCurrent() != null ? device.getIsCurrent() : false);
            return deviceMap;
        }).collect(Collectors.toList());
        
        // 如果用户没有登录设备记录，返回空列表
        return ResponseEntity.ok(devices);
    }

    @GetMapping("/storage")
    @RequiresRole({"admin", "teacher", "student"})
    public ResponseEntity<Map<String, Object>> getStorageInfo(@CurrentUser Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        
        Map<String, Object> storage = new HashMap<>();
        
        // 计算用户实际存储使用情况（基于提交的作业数量估算）
        List<Submission> submissions = submissionMapper.findByStudentId(userId);
        
        // 估算每个作业文件平均大小为 2MB
        long homeworkSize = submissions.size() * 2L; // MB
        
        // 总存储配额：10GB = 10240MB
        long totalStorage = 10240; // MB
        
        // 如果用户是教师，增加课程相关的存储
        if ("teacher".equals(user.getRole())) {
            // 教师额外存储空间
            homeworkSize += 50; // 基础教学资料
        }
        
        // 计算课件、作业、笔记的分布（估算）
        long lectureSize = (long)(homeworkSize * 0.5); // 课件占 50%
        long noteSize = (long)(homeworkSize * 0.25);   // 笔记占 25%
        homeworkSize = (long)(homeworkSize * 0.25);    // 作业占 25%
        
        long usedStorage = lectureSize + homeworkSize + noteSize;
        
        storage.put("used", usedStorage);
        storage.put("total", totalStorage);
        storage.put("unit", "MB");
        
        List<Map<String, Object>> breakdown = new ArrayList<>();
        
        // 课件
        Map<String, Object> item1 = new HashMap<>();
        item1.put("name", "课件");
        item1.put("size", lectureSize);
        item1.put("percent", totalStorage > 0 ? (int)(lectureSize * 100 / totalStorage) : 0);
        breakdown.add(item1);
        
        // 作业
        Map<String, Object> item2 = new HashMap<>();
        item2.put("name", "作业");
        item2.put("size", homeworkSize);
        item2.put("percent", totalStorage > 0 ? (int)(homeworkSize * 100 / totalStorage) : 0);
        breakdown.add(item2);
        
        // 笔记
        Map<String, Object> item3 = new HashMap<>();
        item3.put("name", "笔记");
        item3.put("size", noteSize);
        item3.put("percent", totalStorage > 0 ? (int)(noteSize * 100 / totalStorage) : 0);
        breakdown.add(item3);
        
        storage.put("breakdown", breakdown);
        return ResponseEntity.ok(storage);
    }

    @GetMapping("/medals")
    @RequiresRole({"admin", "teacher", "student"})
    public ResponseEntity<List<Map<String, Object>>> getMedals(@CurrentUser Long userId) {
        System.out.println("=== getMedals called, userId: " + userId);
        
        // 从数据库查询用户已获得的勋章
        List<Medal> earnedMedals = medalMapper.findByUserId(userId);
        System.out.println("Found medals: " + (earnedMedals != null ? earnedMedals.size() : "null"));
        
        // 构建勋章列表，包含已获得和未获得的
        List<Map<String, Object>> medals = new ArrayList<>();
        
        // 将已获得的勋章转换为响应格式
        for (Medal medal : earnedMedals) {
            Map<String, Object> medalMap = new HashMap<>();
            medalMap.put("id", medal.getId());
            medalMap.put("name", medal.getName());
            medalMap.put("icon", medal.getIcon());
            medalMap.put("description", medal.getDescription());
            medalMap.put("earned", true);
            medalMap.put("achievedAt", medal.getCreatedAt());
            medals.add(medalMap);
        }
        
        // 如果用户没有获得任何勋章，返回空列表
        return ResponseEntity.ok(medals);
    }

    @GetMapping("/home/today-task")
    @RequiresRole({"admin", "teacher", "student"})
    public ResponseEntity<Map<String, Object>> getTodayTask(@CurrentUser Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        
        Map<String, Object> task = new HashMap<>();
        
        // 查询待完成的作业数量
        List<Submission> pendingSubmissions = submissionMapper.findByStudentId(userId).stream()
            .filter(s -> "submitted".equals(s.getStatus()))
            .collect(Collectors.toList());
        
        task.put("homeworkCount", pendingSubmissions.size());
        
        // 获取作业标题列表
        List<String> titles = pendingSubmissions.stream()
            .limit(3) // 只显示前3个
            .map(Submission::getContent)
            .filter(content -> content != null && content.length() > 0)
            .map(content -> content.length() > 20 ? content.substring(0, 20) + "..." : content)
            .collect(Collectors.toList());
        task.put("homeworkTitles", titles.toArray(new String[0]));
        
        // 获取最近截止日期
        if (!pendingSubmissions.isEmpty()) {
            task.put("deadline", pendingSubmissions.get(0).getSubmittedAt().plusDays(7).toString());
        }
        
        task.put("courseName", "我的课程");
        task.put("studyHours", 2);
        return ResponseEntity.ok(task);
    }

    @GetMapping("/home/overview")
    @RequiresRole({"admin", "teacher", "student"})
    public ResponseEntity<Map<String, Object>> getHomeOverview(@CurrentUser Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        
        Map<String, Object> overview = new HashMap<>();
        
        // 查询用户已报名的课程数量
        List<Enrollment> enrollments = enrollmentMapper.findByStudentId(userId);
        int totalCourses = enrollments.size();
        int completedCourses = (int) enrollments.stream()
            .filter(e -> "completed".equals(e.getStatus()))
            .count();
        
        overview.put("totalCourses", totalCourses);
        overview.put("completedCourses", completedCourses);
        
        // 查询平均成绩
        List<Grade> grades = new ArrayList<>(); // 这里需要通过其他方式获取成绩
        double averageGrade = 0;
        overview.put("averageGrade", averageGrade > 0 ? averageGrade : 0);
        
        // 估算学习时长（基于已完成的课程数量）
        int studyHours = completedCourses * 12; // 假设每门课程12小时
        overview.put("studyHours", studyHours);
        overview.put("totalAnnotations", 0); // 批注功能暂不支持
        overview.put("rank", 0); // 排名功能暂不支持
        return ResponseEntity.ok(overview);
    }

    @PutMapping("/password")
    @RequiresRole({"admin", "teacher", "student"})
    public ResponseEntity<Map<String, Object>> changePassword(
            @CurrentUser Long userId,
            @Valid @RequestBody ChangePasswordRequest request) {
        
        // 获取当前用户
        User user = userMapper.findById(userId);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        
        // 验证当前密码
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("code", 400);
            errorResponse.put("message", "当前密码错误");
            errorResponse.put("data", null);
            return ResponseEntity.badRequest().body(errorResponse);
        }
        
        // 加密新密码并更新
        String encodedNewPassword = passwordEncoder.encode(request.getNewPassword());
        user.setPassword(encodedNewPassword);
        userMapper.update(user);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "密码修改成功");
        response.put("data", null);
        return ResponseEntity.ok(response);
    }
}
