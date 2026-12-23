package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.Admin;
import com.cloudlecture.platform.entity.AdminPermission;
import com.cloudlecture.platform.entity.Student;
import com.cloudlecture.platform.entity.Teacher;
import com.cloudlecture.platform.entity.User;
import com.cloudlecture.platform.mapper.*;
import com.cloudlecture.platform.security.RequiresRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/admin/permissions")
public class AdminPermissionController {

    @Autowired
    private AdminMapper adminMapper;

    @Autowired
    private AdminPermissionMapper adminPermissionMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    private static final Map<String, String> ADMIN_TYPE_NAMES = new HashMap<>();
    static {
        ADMIN_TYPE_NAMES.put("super", "超级管理员");
        ADMIN_TYPE_NAMES.put("content", "内容管理员");
        ADMIN_TYPE_NAMES.put("user", "用户管理员");
        ADMIN_TYPE_NAMES.put("course", "课程管理员");
        ADMIN_TYPE_NAMES.put("lecture", "讲义管理员");
        ADMIN_TYPE_NAMES.put("general", "普通管理员");
    }

    private static final Map<String, String[]> ADMIN_TYPE_PERMISSIONS = new HashMap<>();
    static {
        ADMIN_TYPE_PERMISSIONS.put("super", new String[]{"user", "lecture", "course", "homework", "medal", "config", "stats", "system"});
        ADMIN_TYPE_PERMISSIONS.put("content", new String[]{"lecture", "course", "homework", "announcement"});
        ADMIN_TYPE_PERMISSIONS.put("user", new String[]{"user", "stats"});
        ADMIN_TYPE_PERMISSIONS.put("course", new String[]{"course", "class", "enrollment"});
        ADMIN_TYPE_PERMISSIONS.put("lecture", new String[]{"lecture", "announcement"});
        ADMIN_TYPE_PERMISSIONS.put("general", new String[]{"lecture", "course"});
    }

    @GetMapping("/list")
    @RequiresRole("admin")
    public Map<String, Object> listAdmins() {
        List<Admin> admins = adminMapper.findAll();
        List<Map<String, Object>> result = new ArrayList<>();

        for (Admin admin : admins) {
            Map<String, Object> adminInfo = new HashMap<>();
            adminInfo.put("id", admin.getId());
            adminInfo.put("userId", admin.getUserId());
            adminInfo.put("name", admin.getName());
            adminInfo.put("avatar", admin.getAvatar());
            adminInfo.put("level", admin.getLevel());
            adminInfo.put("adminType", admin.getAdminType());
            adminInfo.put("adminTypeName", ADMIN_TYPE_NAMES.getOrDefault(admin.getAdminType(), "未知"));
            adminInfo.put("isSuperAdmin", admin.getIsSuperAdmin() != null && admin.getIsSuperAdmin());

            User user = userMapper.findById(admin.getUserId());
            if (user != null) {
                adminInfo.put("username", user.getUsername());
            }

            result.add(adminInfo);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("list", result);
        return response;
    }

    @GetMapping("/types")
    @RequiresRole("admin")
    public Map<String, Object> getAdminTypes() {
        List<Map<String, Object>> types = new ArrayList<>();

        for (Map.Entry<String, String> entry : ADMIN_TYPE_NAMES.entrySet()) {
            Map<String, Object> type = new HashMap<>();
            type.put("key", entry.getKey());
            type.put("name", entry.getValue());
            type.put("permissions", ADMIN_TYPE_PERMISSIONS.getOrDefault(entry.getKey(), new String[]{}));
            types.add(type);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("types", types);
        return response;
    }

    @PostMapping("/assign")
    @RequiresRole("admin")
    public Map<String, Object> assignAdmin(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();

        Long userId = ((Number) request.get("userId")).longValue();
        String adminType = (String) request.get("adminType");
        Integer level = request.get("level") != null ? ((Number) request.get("level")).intValue() : 1;
        Boolean isSuperAdmin = request.get("isSuperAdmin") != null && (Boolean) request.get("isSuperAdmin");

        User user = userMapper.findById(userId);
        if (user == null) {
            response.put("success", false);
            response.put("message", "用户不存在");
            return response;
        }

        Admin existingAdmin = adminMapper.findByUserId(userId);
        if (existingAdmin != null) {
            response.put("success", false);
            response.put("message", "该用户已是管理员");
            return response;
        }

        LocalDateTime now = LocalDateTime.now();

        Admin admin = new Admin();
        admin.setUserId(userId);
        admin.setName(getUserName(user.getId()));
        admin.setAvatar(null);
        admin.setLevel(level);
        admin.setAdminType(adminType);
        admin.setIsSuperAdmin(isSuperAdmin);
        admin.setCreatedAt(now);
        admin.setUpdatedAt(now);

        if (!isSuperAdmin && adminType != null && ADMIN_TYPE_PERMISSIONS.containsKey(adminType)) {
            String[] perms = ADMIN_TYPE_PERMISSIONS.get(adminType);
            admin.setPermissions(String.join(",", perms));
        }

        adminMapper.insert(admin);

        response.put("success", true);
        response.put("message", "管理员分配成功");
        response.put("adminId", admin.getId());

        return response;
    }

    @PutMapping("/update/{adminId}")
    @RequiresRole("admin")
    public Map<String, Object> updateAdmin(@PathVariable Long adminId, @RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();

        Admin admin = adminMapper.findById(adminId);
        if (admin == null) {
            response.put("success", false);
            response.put("message", "管理员不存在");
            return response;
        }

        if (request.containsKey("adminType")) {
            admin.setAdminType((String) request.get("adminType"));
        }
        if (request.containsKey("level")) {
            admin.setLevel(((Number) request.get("level")).intValue());
        }
        if (request.containsKey("isSuperAdmin")) {
            admin.setIsSuperAdmin((Boolean) request.get("isSuperAdmin"));
        }
        if (request.containsKey("permissions")) {
            admin.setPermissions((String) request.get("permissions"));
        }

        admin.setUpdatedAt(LocalDateTime.now());

        adminMapper.update(admin);

        response.put("success", true);
        response.put("message", "管理员信息更新成功");

        return response;
    }

    @DeleteMapping("/revoke/{adminId}")
    @RequiresRole("admin")
    public Map<String, Object> revokeAdmin(@PathVariable Long adminId) {
        Map<String, Object> response = new HashMap<>();

        Admin admin = adminMapper.findById(adminId);
        if (admin == null) {
            response.put("success", false);
            response.put("message", "管理员不存在");
            return response;
        }

        adminPermissionMapper.deleteByAdminId(adminId);
        adminMapper.deleteById(adminId);

        response.put("success", true);
        response.put("message", "管理员权限已撤销");

        return response;
    }

    @GetMapping("/user/{userId}")
    @RequiresRole("admin")
    public Map<String, Object> getUserAdminStatus(@PathVariable Long userId) {
        Map<String, Object> response = new HashMap<>();

        Admin admin = adminMapper.findByUserId(userId);
        if (admin == null) {
            response.put("isAdmin", false);
            return response;
        }

        response.put("isAdmin", true);
        response.put("adminId", admin.getId());
        response.put("adminType", admin.getAdminType());
        response.put("adminTypeName", ADMIN_TYPE_NAMES.getOrDefault(admin.getAdminType(), "未知"));
        response.put("level", admin.getLevel());
        response.put("isSuperAdmin", admin.getIsSuperAdmin() != null && admin.getIsSuperAdmin());
        response.put("permissions", admin.getPermissions());

        return response;
    }

    @GetMapping("/search")
    @RequiresRole("admin")
    public Map<String, Object> searchNonAdmins(@RequestParam String keyword) {
        List<User> users = userMapper.findAll();
        List<Map<String, Object>> result = new ArrayList<>();

        for (User user : users) {
            if (!user.getUsername().contains(keyword) && !getUserName(user.getId()).contains(keyword)) {
                continue;
            }

            Admin admin = adminMapper.findByUserId(user.getId());
            if (admin != null) {
                continue;
            }

            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("userId", user.getId());
            userInfo.put("username", user.getUsername());
            userInfo.put("name", getUserName(user.getId()));
            userInfo.put("role", user.getRole());
            result.add(userInfo);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("list", result);
        return response;
    }

    private String getUserName(Long userId) {
        Admin admin = adminMapper.findByUserId(userId);
        if (admin != null) {
            return admin.getName();
        }
        Student student = studentMapper.findByUserId(userId);
        if (student != null) {
            return student.getName();
        }
        Teacher teacher = teacherMapper.findByUserId(userId);
        if (teacher != null) {
            return teacher.getName();
        }
        return "";
    }
}
