package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.LoginDevice;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.LoginDeviceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/devices")
public class LoginDeviceController {

    @Autowired
    private LoginDeviceService loginDeviceService;

    // 获取我的设备列表
    @GetMapping("/my")
    @RequiresRole({"student", "teacher", "admin"})
    public List<LoginDevice> getMyDevices(@RequestAttribute("userId") Long userId) {
        return loginDeviceService.getDevicesByUserId(userId);
    }

    // 获取我的设备统计
    @GetMapping("/my/stats")
    @RequiresRole({"student", "teacher", "admin"})
    public Map<String, Object> getMyDeviceStats(@RequestAttribute("userId") Long userId) {
        return loginDeviceService.getDeviceStats(userId);
    }

    // 注册新设备
    @PostMapping("/register")
    @RequiresRole({"student", "teacher", "admin"})
    public Map<String, Object> registerDevice(
            @RequestAttribute("userId") Long userId,
            @RequestBody Map<String, Object> request) {
        
        String deviceName = (String) request.get("deviceName");
        if (deviceName == null || deviceName.trim().isEmpty()) {
            deviceName = "未知设备";
        }

        LoginDevice device = loginDeviceService.registerDevice(userId, deviceName);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "设备注册成功");
        result.put("device", device);
        result.put("deviceToken", device.getDeviceToken());
        return result;
    }

    // 更新设备活跃状态
    @PostMapping("/{deviceId}/heartbeat")
    @RequiresRole({"student", "teacher", "admin"})
    public Map<String, Object> updateDeviceActivity(
            @RequestAttribute("userId") Long userId,
            @PathVariable Long deviceId) {
        
        LoginDevice device = loginDeviceService.getDeviceById(deviceId);
        if (device == null || !device.getUserId().equals(userId)) {
            throw new RuntimeException("设备不存在或无权操作");
        }

        loginDeviceService.updateDeviceActivity(deviceId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "设备状态已更新");
        return result;
    }

    // 切换设备
    @PostMapping("/{deviceId}/switch")
    @RequiresRole({"student", "teacher", "admin"})
    public Map<String, Object> switchDevice(
            @RequestAttribute("userId") Long userId,
            @PathVariable Long deviceId) {
        
        loginDeviceService.switchDevice(userId, deviceId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "设备切换成功");
        return result;
    }

    // 移除设备
    @DeleteMapping("/{deviceId}")
    @RequiresRole({"student", "teacher", "admin"})
    public Map<String, Object> removeDevice(
            @RequestAttribute("userId") Long userId,
            @PathVariable Long deviceId) {
        
        loginDeviceService.removeDevice(userId, deviceId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "设备已移除");
        return result;
    }

    // 移除所有设备
    @DeleteMapping("/all")
    @RequiresRole({"student", "teacher", "admin"})
    public Map<String, Object> removeAllDevices(@RequestAttribute("userId") Long userId) {
        loginDeviceService.removeAllDevices(userId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "所有设备已移除");
        return result;
    }

    // 管理员：获取用户的设备列表
    @GetMapping("/user/{userId}")
    @RequiresRole("admin")
    public List<LoginDevice> getUserDevices(@PathVariable Long userId) {
        return loginDeviceService.getDevicesByUserId(userId);
    }

    // 管理员：获取用户设备统计
    @GetMapping("/user/{userId}/stats")
    @RequiresRole("admin")
    public Map<String, Object> getUserDeviceStats(@PathVariable Long userId) {
        return loginDeviceService.getDeviceStats(userId);
    }

    // 管理员：获取所有设备
    @GetMapping("/all")
    @RequiresRole("admin")
    public List<LoginDevice> getAllDevices() {
        return loginDeviceService.getAllDevices();
    }
}
