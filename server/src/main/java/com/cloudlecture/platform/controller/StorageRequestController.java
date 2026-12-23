package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.StorageRequest;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.StorageRequestService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/storage-requests")
public class StorageRequestController {

    @Autowired
    private StorageRequestService storageRequestService;

    // 获取我的存储空间申请
    @GetMapping("/my")
    @RequiresRole({"student", "teacher"})
    public List<StorageRequest> getMyRequests(@RequestAttribute("userId") Long userId) {
        return storageRequestService.getRequestsByUserId(userId);
    }

    // 创建存储空间申请
    @PostMapping
    @RequiresRole({"student", "teacher"})
    public StorageRequest createRequest(@RequestAttribute("userId") Long userId, @RequestBody Map<String, Object> request) {
        Long currentCapacity = Long.valueOf(request.get("currentCapacity").toString());
        Long targetCapacity = Long.valueOf(request.get("targetCapacity").toString());
        String reason = (String) request.get("reason");

        if (targetCapacity <= currentCapacity) {
            throw new RuntimeException("目标容量必须大于当前容量");
        }

        if (reason == null || reason.trim().isEmpty()) {
            throw new RuntimeException("申请理由不能为空");
        }

        return storageRequestService.createRequest(userId, currentCapacity, targetCapacity, reason);
    }

    // 获取所有存储空间申请（管理员）
    @GetMapping
    @RequiresRole("admin")
    public List<StorageRequest> getAllRequests() {
        return storageRequestService.getAllRequests();
    }

    // 获取待处理申请（管理员）
    @GetMapping("/pending")
    @RequiresRole("admin")
    public List<StorageRequest> getPendingRequests() {
        return storageRequestService.getPendingRequests();
    }

    // 按状态获取申请（管理员）
    @GetMapping("/status/{status}")
    @RequiresRole("admin")
    public List<StorageRequest> getRequestsByStatus(@PathVariable String status) {
        return storageRequestService.getRequestsByStatus(status);
    }

    // 获取存储空间申请统计（管理员）
    @GetMapping("/stats")
    @RequiresRole("admin")
    public Map<String, Object> getStorageStats() {
        return storageRequestService.getStorageStats();
    }

    // 批准存储空间申请（管理员）
    @PostMapping("/{requestId}/approve")
    @RequiresRole("admin")
    public Map<String, Object> approveRequest(
            @RequestAttribute("userId") Long adminId,
            @PathVariable Long requestId) {
        
        StorageRequest request = storageRequestService.approveRequest(requestId, adminId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "申请已通过");
        result.put("request", request);
        return result;
    }

    // 拒绝存储空间申请（管理员）
    @PostMapping("/{requestId}/reject")
    @RequiresRole("admin")
    public Map<String, Object> rejectRequest(
            @RequestAttribute("userId") Long adminId,
            @PathVariable Long requestId,
            @RequestBody Map<String, Object> requestBody) {
        
        String reason = (String) requestBody.get("reason");
        StorageRequest request = storageRequestService.rejectRequest(requestId, adminId, reason);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "申请已拒绝");
        result.put("request", request);
        return result;
    }

    // 删除存储空间申请（管理员）
    @DeleteMapping("/{requestId}")
    @RequiresRole("admin")
    public Map<String, Object> deleteRequest(@PathVariable Long requestId) {
        storageRequestService.deleteRequest(requestId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "申请已删除");
        return result;
    }

    // 获取申请详情
    @GetMapping("/{requestId}")
    @RequiresRole({"student", "teacher", "admin"})
    public StorageRequest getRequestById(
            @RequestAttribute("userId") Long userId,
            @RequestAttribute("role") String role,
            @PathVariable Long requestId) {
        
        StorageRequest request = storageRequestService.getRequestById(requestId);
        if (request == null) {
            throw new RuntimeException("申请不存在");
        }
        
        // 非管理员只能查看自己的申请
        if (!"admin".equals(role) && !request.getUserId().equals(userId)) {
            throw new RuntimeException("无权查看此申请");
        }
        
        return request;
    }
}
