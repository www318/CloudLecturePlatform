package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.security.RequiresRole;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class TestController {

    @GetMapping("/hello")
    public Map<String, Object> hello() {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Spring is working!");
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }

    @GetMapping("/protected")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> protectedEndpoint(@RequestAttribute("userId") Long userId,
                                                  @RequestAttribute("username") String username,
                                                  @RequestAttribute("role") String role) {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "访问成功！这是一个受保护的端点");
        response.put("userId", userId);
        response.put("username", username);
        response.put("role", role);
        return response;
    }

    @GetMapping("/user/info")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getUserInfo(@RequestAttribute("userId") Long userId,
                                            @RequestAttribute("username") String username,
                                            @RequestAttribute("role") String role) {
        Map<String, Object> response = new HashMap<>();
        response.put("userId", userId);
        response.put("username", username);
        response.put("role", role);
        return response;
    }

    @GetMapping("/validate")
    public Map<String, Object> validateToken() {
        Map<String, Object> response = new HashMap<>();
        response.put("valid", true);
        response.put("message", "Token有效");
        return response;
    }
}
