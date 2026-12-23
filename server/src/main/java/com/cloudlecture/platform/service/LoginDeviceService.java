package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.LoginDevice;
import com.cloudlecture.platform.mapper.LoginDeviceMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class LoginDeviceService {

    @Autowired
    private LoginDeviceMapper loginDeviceMapper;

    @Autowired
    private WebSocketService webSocketService;

    public LoginDevice getDeviceById(Long id) {
        return loginDeviceMapper.findById(id);
    }

    public List<LoginDevice> getDevicesByUserId(Long userId) {
        return loginDeviceMapper.findByUserId(userId);
    }

    @Transactional
    public LoginDevice registerDevice(Long userId, String deviceName) {
        // 生成设备token
        String deviceToken = UUID.randomUUID().toString();
        
        // 检查是否已存在相同设备
        LoginDevice existingDevice = loginDeviceMapper.findByUserIdAndDeviceToken(userId, deviceToken);
        if (existingDevice != null) {
            // 更新现有设备的最后活跃时间
            existingDevice.setLastActive(LocalDateTime.now());
            existingDevice.setIsCurrent(true);
            loginDeviceMapper.update(existingDevice);
            
            // 将其他设备设为非当前
            loginDeviceMapper.setAllOffline(userId);
            loginDeviceMapper.setCurrentDevice(existingDevice.getId(), true);
            
            return existingDevice;
        }

        // 将用户的所有其他设备设为非当前
        loginDeviceMapper.setAllOffline(userId);

        // 创建新设备记录
        LoginDevice device = new LoginDevice();
        device.setUserId(userId);
        device.setDeviceName(deviceName);
        device.setDeviceToken(deviceToken);
        device.setLastActive(LocalDateTime.now());
        device.setIsCurrent(true);
        device.setCreatedAt(LocalDateTime.now());

        loginDeviceMapper.insert(device);

        // 如果设备数量超过5个，删除最早的设备
        List<LoginDevice> devices = loginDeviceMapper.findByUserId(userId);
        if (devices.size() > 5) {
            // 删除最早的非当前设备
            for (int i = devices.size() - 1; i >= 0; i--) {
                LoginDevice d = devices.get(i);
                if (!Boolean.TRUE.equals(d.getIsCurrent())) {
                    loginDeviceMapper.deleteById(d.getId());
                    break;
                }
            }
        }

        return device;
    }

    @Transactional
    public void updateDeviceActivity(Long deviceId) {
        loginDeviceMapper.updateLastActive(deviceId);
    }

    @Transactional
    public void switchDevice(Long userId, Long deviceId) {
        // 验证设备属于该用户
        LoginDevice device = loginDeviceMapper.findById(deviceId);
        if (device == null || !device.getUserId().equals(userId)) {
            throw new RuntimeException("设备不存在或无权操作");
        }

        // 将所有设备设为非当前
        loginDeviceMapper.setAllOffline(userId);
        
        // 将指定设备设为当前
        loginDeviceMapper.setCurrentDevice(deviceId, true);
    }

    @Transactional
    public void removeDevice(Long userId, Long deviceId) {
        // 验证设备属于该用户
        LoginDevice device = loginDeviceMapper.findById(deviceId);
        if (device == null || !device.getUserId().equals(userId)) {
            throw new RuntimeException("设备不存在或无权操作");
        }

        // 不能删除当前设备
        if (Boolean.TRUE.equals(device.getIsCurrent())) {
            throw new RuntimeException("不能移除当前登录的设备");
        }

        loginDeviceMapper.deleteById(deviceId);
    }

    @Transactional
    public void removeAllDevices(Long userId) {
        loginDeviceMapper.deleteByUserId(userId);
    }

    public int getDeviceCount(Long userId) {
        return loginDeviceMapper.countByUserId(userId);
    }

    // 检查设备是否在线
    public boolean isDeviceOnline(Long deviceId) {
        LoginDevice device = loginDeviceMapper.findById(deviceId);
        if (device == null) {
            return false;
        }
        
        // 如果最后活跃时间在30分钟内，认为在线
        LocalDateTime lastActive = device.getLastActive();
        if (lastActive == null) {
            return false;
        }
        
        return lastActive.isAfter(LocalDateTime.now().minusMinutes(30));
    }

    // 获取设备统计信息
    public Map<String, Object> getDeviceStats(Long userId) {
        Map<String, Object> stats = new HashMap<>();
        
        List<LoginDevice> devices = loginDeviceMapper.findByUserId(userId);
        int totalDevices = devices.size();
        int onlineDevices = 0;
        int currentDevices = 0;
        
        for (LoginDevice device : devices) {
            if (Boolean.TRUE.equals(device.getIsCurrent())) {
                currentDevices++;
            }
            if (isDeviceOnline(device.getId())) {
                onlineDevices++;
            }
        }
        
        stats.put("totalDevices", totalDevices);
        stats.put("onlineDevices", onlineDevices);
        stats.put("currentDevices", currentDevices);
        
        return stats;
    }

    // 获取所有设备（管理员）
    public List<LoginDevice> getAllDevices() {
        return loginDeviceMapper.findAll();
    }
}
