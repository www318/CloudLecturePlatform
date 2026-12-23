package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.Share;
import com.cloudlecture.platform.mapper.ShareMapper;
import com.cloudlecture.platform.security.RequiresRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/shares")
public class ShareController {

    @Autowired
    private ShareMapper shareMapper;

    @GetMapping
    public List<Share> getAllShares() {
        return shareMapper.findAll();
    }

    @GetMapping("/lecture/{lectureId}")
    public List<Share> getSharesByLecture(@PathVariable Long lectureId) {
        return shareMapper.findByLectureId(lectureId);
    }

    @GetMapping("/student/{studentId}")
    public List<Share> getSharesByStudent(@PathVariable Long studentId) {
        return shareMapper.findByStudentId(studentId);
    }

    @PostMapping
    public Map<String, Object> createShare(@RequestBody Map<String, Object> request) {
        Share share = new Share();
        share.setLectureId(Long.parseLong(request.get("lectureId").toString()));
        share.setStudentId(request.get("studentId") != null ? Long.parseLong(request.get("studentId").toString()) : null);
        share.setShareType((String) request.get("shareType"));
        share.setShareCode(UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        share.setRemark((String) request.get("remark"));
        share.setCreatedAt(LocalDateTime.now());
        share.setExpiresAt(LocalDateTime.now().plusDays(7));
        share.setIsActive(true);
        
        shareMapper.insert(share);
        
        Map<String, Object> result = new HashMap<>();
        result.put("id", share.getId());
        result.put("shareCode", share.getShareCode());
        result.put("message", "分享创建成功");
        return result;
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> deleteShare(@PathVariable Long id) {
        shareMapper.deleteById(id);
        Map<String, Object> result = new HashMap<>();
        result.put("message", "分享已取消");
        return result;
    }
}
