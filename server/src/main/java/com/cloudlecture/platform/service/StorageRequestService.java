package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.StorageRequest;
import com.cloudlecture.platform.mapper.StorageRequestMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StorageRequestService {

    @Autowired
    private StorageRequestMapper storageRequestMapper;

    @Autowired
    private WebSocketService webSocketService;

    public StorageRequest getRequestById(Long id) {
        return storageRequestMapper.findById(id);
    }

    public List<StorageRequest> getAllRequests() {
        return storageRequestMapper.findAll();
    }

    public List<StorageRequest> getRequestsByUserId(Long userId) {
        return storageRequestMapper.findByUserId(userId);
    }

    public List<StorageRequest> getRequestsByStatus(String status) {
        return storageRequestMapper.findByStatus(status);
    }

    public List<StorageRequest> getPendingRequests() {
        return storageRequestMapper.findPendingRequests();
    }

    @Transactional
    public StorageRequest createRequest(Long userId, Long currentCapacity, Long targetCapacity, String reason) {
        // 检查用户是否有待处理的申请
        List<StorageRequest> pendingRequests = storageRequestMapper.findByUserId(userId);
        boolean hasPending = pendingRequests.stream()
            .anyMatch(r -> "pending".equals(r.getStatus()));
        
        if (hasPending) {
            throw new RuntimeException("您有未处理的存储空间申请，请等待审批");
        }

        StorageRequest request = new StorageRequest();
        request.setUserId(userId);
        request.setCurrentCapacity(currentCapacity);
        request.setTargetCapacity(targetCapacity);
        request.setReason(reason);
        request.setStatus("pending");
        request.setCreatedAt(LocalDateTime.now());

        storageRequestMapper.insert(request);
        
        // 通知管理员有新申请
        webSocketService.sendNotification(1L, "STORAGE_REQUEST", 
            "新的存储空间申请", 
            "用户 " + userId + " 申请将存储空间从 " + currentCapacity + "MB 扩容到 " + targetCapacity + "MB");

        return request;
    }

    @Transactional
    public StorageRequest approveRequest(Long requestId, Long adminId) {
        StorageRequest request = storageRequestMapper.findById(requestId);
        if (request == null) {
            throw new RuntimeException("申请不存在");
        }

        if (!"pending".equals(request.getStatus())) {
            throw new RuntimeException("该申请已处理");
        }

        request.setStatus("approved");
        storageRequestMapper.updateStatus(requestId, "approved");

        // 通知用户申请已通过
        webSocketService.sendNotification(request.getUserId(), "STORAGE_APPROVED", 
            "存储空间申请已通过", 
            "您的存储空间已从 " + request.getCurrentCapacity() + "MB 扩容到 " + request.getTargetCapacity() + "MB");

        return request;
    }

    @Transactional
    public StorageRequest rejectRequest(Long requestId, Long adminId, String rejectReason) {
        StorageRequest request = storageRequestMapper.findById(requestId);
        if (request == null) {
            throw new RuntimeException("申请不存在");
        }

        if (!"pending".equals(request.getStatus())) {
            throw new RuntimeException("该申请已处理");
        }

        request.setStatus("rejected");
        storageRequestMapper.updateStatus(requestId, "rejected");

        // 通知用户申请被拒绝
        webSocketService.sendNotification(request.getUserId(), "STORAGE_REJECTED", 
            "存储空间申请被拒绝", 
            "原因：" + (rejectReason != null ? rejectReason : "不符合扩容条件"));

        return request;
    }

    @Transactional
    public void deleteRequest(Long requestId) {
        StorageRequest request = storageRequestMapper.findById(requestId);
        if (request == null) {
            throw new RuntimeException("申请不存在");
        }
        storageRequestMapper.deleteById(requestId);
    }

    @Transactional
    public void deleteUserRequests(Long userId) {
        storageRequestMapper.deleteByUserId(userId);
    }

    public int getRequestCountByUserId(Long userId) {
        return storageRequestMapper.countByUserId(userId);
    }

    public int getRequestCountByStatus(String status) {
        return storageRequestMapper.countByStatus(status);
    }

    // 获取统计信息
    public Map<String, Object> getStorageStats() {
        Map<String, Object> stats = new HashMap<>();
        
        int totalRequests = 0;
        int pendingRequests = storageRequestMapper.countByStatus("pending");
        int approvedRequests = storageRequestMapper.countByStatus("approved");
        int rejectedRequests = storageRequestMapper.countByStatus("rejected");
        
        // 计算总数
        totalRequests = pendingRequests + approvedRequests + rejectedRequests;
        
        stats.put("totalRequests", totalRequests);
        stats.put("pendingRequests", pendingRequests);
        stats.put("approvedRequests", approvedRequests);
        stats.put("rejectedRequests", rejectedRequests);
        
        return stats;
    }
}
