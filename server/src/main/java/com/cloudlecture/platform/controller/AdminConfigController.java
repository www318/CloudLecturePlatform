package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.Config;
import com.cloudlecture.platform.entity.Student;
import com.cloudlecture.platform.entity.Teacher;
import com.cloudlecture.platform.entity.User;
import com.cloudlecture.platform.mapper.ConfigMapper;
import com.cloudlecture.platform.mapper.StudentMapper;
import com.cloudlecture.platform.mapper.StorageRequestMapper;
import com.cloudlecture.platform.mapper.TeacherMapper;
import com.cloudlecture.platform.mapper.UserMapper;
import com.cloudlecture.platform.security.RequiresRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/admin/config")
public class AdminConfigController {

    private final Map<String, Map<String, Object>> configStore = new HashMap<>();

    @Autowired
    private ConfigMapper configMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private StorageRequestMapper storageRequestMapper;

    public AdminConfigController() {
        initDefaultConfig();
    }

    private void initDefaultConfig() {
        Map<String, Object> storage = new HashMap<>();
        storage.put("total", 500);
        storage.put("studentDefault", 5);
        storage.put("teacherDefault", 20);
        configStore.put("storage", storage);

        Map<String, Object> file = new HashMap<>();
        file.put("formats", Arrays.asList("PDF", "Word", "PPT"));
        file.put("maxSize", 20);
        configStore.put("file", file);

        Map<String, Object> sys = new HashMap<>();
        sys.put("cacheHours", 24);
        sys.put("trashDays", 30);
        sys.put("maxRetry", 5);
        configStore.put("system", sys);
    }

    @GetMapping
    @RequiresRole("admin")
    public Map<String, Object> getAllConfig() {
        Map<String, Object> result = new HashMap<>();
        result.put("storage", configStore.get("storage"));
        result.put("file", configStore.get("file"));
        result.put("system", configStore.get("system"));
        return result;
    }

    @PutMapping
    @RequiresRole("admin")
    public Map<String, Object> updateConfig(@RequestBody Map<String, Object> request) {
        if (request.containsKey("storage")) {
            configStore.put("storage", (Map<String, Object>) request.get("storage"));
        }
        if (request.containsKey("file")) {
            configStore.put("file", (Map<String, Object>) request.get("file"));
        }
        if (request.containsKey("system")) {
            configStore.put("system", (Map<String, Object>) request.get("system"));
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("message", "配置已更新");
        return result;
    }

    @GetMapping("/permissions")
    @RequiresRole("admin")
    public Map<String, Object> getPermissions() {
        List<Map<String, Object>> permissions = new ArrayList<>();
        
        Map<String, Object> userPerm = new HashMap<>();
        userPerm.put("module", "user");
        userPerm.put("admin", Arrays.asList("view", "create", "edit", "delete"));
        userPerm.put("teacher", Arrays.asList("view"));
        userPerm.put("student", Arrays.asList("view"));
        permissions.add(userPerm);
        
        Map<String, Object> lecturePerm = new HashMap<>();
        lecturePerm.put("module", "lecture");
        lecturePerm.put("admin", Arrays.asList("view", "create", "edit", "delete", "approve"));
        lecturePerm.put("teacher", Arrays.asList("view", "create", "edit", "delete"));
        lecturePerm.put("student", Arrays.asList("view"));
        permissions.add(lecturePerm);
        
        Map<String, Object> coursePerm = new HashMap<>();
        coursePerm.put("module", "course");
        coursePerm.put("admin", Arrays.asList("view", "create", "edit", "delete"));
        coursePerm.put("teacher", Arrays.asList("view", "create", "edit", "delete"));
        coursePerm.put("student", Arrays.asList("view", "enroll"));
        permissions.add(coursePerm);
        
        Map<String, Object> homeworkPerm = new HashMap<>();
        homeworkPerm.put("module", "homework");
        homeworkPerm.put("admin", Arrays.asList("view", "create", "edit", "delete"));
        homeworkPerm.put("teacher", Arrays.asList("view", "create", "edit", "delete", "grade"));
        homeworkPerm.put("student", Arrays.asList("view", "submit"));
        permissions.add(homeworkPerm);
        
        Map<String, Object> statsPerm = new HashMap<>();
        statsPerm.put("module", "stats");
        statsPerm.put("admin", Arrays.asList("view", "export"));
        statsPerm.put("teacher", Arrays.asList("view", "export"));
        statsPerm.put("student", Arrays.asList("view"));
        permissions.add(statsPerm);
        
        Map<String, Object> configPerm = new HashMap<>();
        configPerm.put("module", "config");
        configPerm.put("admin", Arrays.asList("view", "edit"));
        configPerm.put("teacher", Arrays.asList("view"));
        configPerm.put("student", Arrays.asList());
        permissions.add(configPerm);
        
        Map<String, Object> result = new HashMap<>();
        result.put("permissions", permissions);
        return result;
    }

    @PutMapping("/permissions")
    @RequiresRole("admin")
    public Map<String, Object> savePermissions(@RequestBody Map<String, Object> request) {
        List<Map<String, Object>> permissions = (List<Map<String, Object>>) request.get("permissions");
        
        for (Map<String, Object> perm : permissions) {
            String module = (String) perm.get("module");
            configMapper.savePermissionConfig(module, perm.toString());
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("message", "权限配置已保存");
        return result;
    }

    @GetMapping("/storage-requests")
    @RequiresRole("admin")
    public List<Map<String, Object>> getStorageRequests() {
        List<Map<String, Object>> requests = new ArrayList<>();
        
        List<com.cloudlecture.platform.entity.StorageRequest> storageRequests = storageRequestMapper.findAll();
        for (com.cloudlecture.platform.entity.StorageRequest sr : storageRequests) {
            User user = userMapper.findById(sr.getUserId());
            String userName = "用户 " + sr.getUserId();
            if (user != null) {
                Student student = studentMapper.findByUserId(user.getId());
                if (student != null) {
                    userName = student.getName();
                } else {
                    Teacher teacher = teacherMapper.findByUserId(user.getId());
                    if (teacher != null) {
                        userName = teacher.getName();
                    }
                }
            }
            
            Map<String, Object> r = new HashMap<>();
            r.put("id", sr.getId());
            r.put("user", userName);
            r.put("userId", sr.getUserId());
            r.put("current", sr.getCurrentCapacity() != null ? sr.getCurrentCapacity() : 5);
            r.put("target", sr.getTargetCapacity() != null ? sr.getTargetCapacity() : 10);
            r.put("status", sr.getStatus());
            r.put("reason", sr.getReason());
            requests.add(r);
        }
        
        return requests;
    }

    @PostMapping("/storage-requests/{id}/approve")
    @RequiresRole("admin")
    public Map<String, Object> approveRequest(@PathVariable Long id) {
        storageRequestMapper.updateStatus(id, "approved");
        Map<String, Object> result = new HashMap<>();
        result.put("message", "申请已通过");
        return result;
    }

    @PostMapping("/storage-requests/{id}/reject")
    @RequiresRole("admin")
    public Map<String, Object> rejectRequest(@PathVariable Long id) {
        storageRequestMapper.updateStatus(id, "rejected");
        Map<String, Object> result = new HashMap<>();
        result.put("message", "申请已驳回");
        return result;
    }
}
