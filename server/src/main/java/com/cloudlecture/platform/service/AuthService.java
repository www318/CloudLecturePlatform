package com.cloudlecture.platform.service;

import com.cloudlecture.platform.dto.LoginRequest;
import com.cloudlecture.platform.dto.LoginResponse;
import com.cloudlecture.platform.dto.RegisterRequest;
import com.cloudlecture.platform.dto.RegisterResponse;
import com.cloudlecture.platform.entity.Admin;
import com.cloudlecture.platform.entity.Student;
import com.cloudlecture.platform.entity.Teacher;
import com.cloudlecture.platform.entity.User;
import com.cloudlecture.platform.mapper.*;
import com.cloudlecture.platform.security.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class AuthService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private AdminMapper adminMapper;

    @Autowired
    private JwtUtils jwtUtils;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        if (!"student".equals(request.getRole()) && !"teacher".equals(request.getRole())) {
            throw new RuntimeException("只能注册学生或教师角色");
        }

        if (userMapper.existsByUsername(request.getUsername())) {
            throw new RuntimeException("账号已存在");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(request.getRole());
        user.setCreatedAt(LocalDateTime.now());
        userMapper.insert(user);

        LocalDateTime now = LocalDateTime.now();

        if ("student".equals(request.getRole())) {
            Student student = new Student();
            student.setUserId(user.getId());
            student.setName(request.getName());
            student.setAvatar(null);
            student.setLevel(1);
            student.setCreatedAt(now);
            studentMapper.insert(student);
        } else if ("teacher".equals(request.getRole())) {
            Teacher teacher = new Teacher();
            teacher.setUserId(user.getId());
            teacher.setName(request.getName());
            teacher.setAvatar(null);
            teacher.setLevel(1);
            teacher.setCreatedAt(now);
            teacherMapper.insert(teacher);
        }

        return new RegisterResponse("注册成功", user.getId());
    }

    public LoginResponse login(LoginRequest request) {
        User user = userMapper.findByUsername(request.getUsername());

        if (user == null) {
            throw new RuntimeException("账号不存在或密码错误");
        }

        if (!user.getRole().equals(request.getRole())) {
            throw new RuntimeException("账号不存在或角色不匹配");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("账号或密码错误");
        }

        String token = jwtUtils.generateToken(user.getId(), user.getUsername(), user.getRole());

        LoginResponse.UserInfo userInfo = getUserInfo(user);

        return new LoginResponse(token, "Bearer", userInfo);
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
