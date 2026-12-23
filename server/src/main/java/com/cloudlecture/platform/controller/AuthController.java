package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.dto.LoginRequest;
import com.cloudlecture.platform.dto.LoginResponse;
import com.cloudlecture.platform.dto.RegisterRequest;
import com.cloudlecture.platform.dto.RegisterResponse;
import com.cloudlecture.platform.entity.Admin;
import com.cloudlecture.platform.entity.Student;
import com.cloudlecture.platform.entity.Teacher;
import com.cloudlecture.platform.entity.User;
import com.cloudlecture.platform.mapper.AdminMapper;
import com.cloudlecture.platform.mapper.StudentMapper;
import com.cloudlecture.platform.mapper.TeacherMapper;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired(required = false)
    private AuthService authService;

    @Autowired(required = false)
    private StudentMapper studentMapper;

    @Autowired(required = false)
    private TeacherMapper teacherMapper;

    @Autowired(required = false)
    private AdminMapper adminMapper;

    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @GetMapping("/test")
    public Map<String, Object> test() {
        Map<String, Object> result = new HashMap<>();
        result.put("authService", authService != null);
        result.put("studentMapper", studentMapper != null);
        result.put("teacherMapper", teacherMapper != null);
        result.put("adminMapper", adminMapper != null);
        result.put("message", "AuthController is working");
        return result;
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/register")
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @GetMapping("/info")
    @RequiresRole({"admin", "teacher", "student"})
    public LoginResponse.UserInfo getInfo(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        User user = new User();
        user.setId(userId);
        user.setUsername((String) request.getAttribute("username"));
        user.setRole((String) request.getAttribute("role"));

        return getUserInfo(user);
    }

    @PostMapping("/logout")
    public Map<String, Object> logout() {
        Map<String, Object> response = new java.util.HashMap<>();
        response.put("message", "退出成功");
        return response;
    }

    private LoginResponse.UserInfo getUserInfo(User user) {
        if ("student".equals(user.getRole())) {
            Student student = studentMapper.findByUserId(user.getId());
            if (student != null) {
                return new LoginResponse.UserInfo(
                    user.getId(),
                    user.getUsername(),
                    student.getName(),
                    user.getRole(),
                    student.getAvatar(),
                    student.getLevel(),
                    student.getCreatedAt() != null ? student.getCreatedAt().format(formatter) : null
                );
            }
        } else if ("teacher".equals(user.getRole())) {
            Teacher teacher = teacherMapper.findByUserId(user.getId());
            if (teacher != null) {
                return new LoginResponse.UserInfo(
                    user.getId(),
                    user.getUsername(),
                    teacher.getName(),
                    user.getRole(),
                    teacher.getAvatar(),
                    teacher.getLevel(),
                    teacher.getCreatedAt() != null ? teacher.getCreatedAt().format(formatter) : null
                );
            }
        } else if ("admin".equals(user.getRole())) {
            Admin admin = adminMapper.findByUserId(user.getId());
            if (admin != null) {
                return new LoginResponse.UserInfo(
                    user.getId(),
                    user.getUsername(),
                    admin.getName(),
                    user.getRole(),
                    admin.getAvatar(),
                    admin.getLevel(),
                    admin.getCreatedAt() != null ? admin.getCreatedAt().format(formatter) : null
                );
            }
        }

        return null;
    }
}
