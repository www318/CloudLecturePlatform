package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.SimilarityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/similarity")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class SimilarityController {

    @Autowired
    private SimilarityService similarityService;

    /**
     * 检测作业相似度
     */
    @GetMapping("/homework/{homeworkId}")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> detectPlagiarism(
            @PathVariable Long homeworkId,
            @RequestParam(defaultValue = "50") double threshold) {
        
        List<Map<String, Object>> results = similarityService.detectPlagiarism(homeworkId, threshold);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "success");
        response.put("data", results);
        response.put("total", results.size());
        
        return response;
    }

    /**
     * 检测单个提交与其他提交的相似度
     */
    @GetMapping("/submission/{submissionId}")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> checkSubmission(@PathVariable Long submissionId) {
        double similarity = similarityService.checkSubmissionSimilarity(submissionId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "success");
        response.put("data", Map.of(
            "submissionId", submissionId,
            "maxSimilarity", similarity,
            "isSuspicious", similarity >= 70
        ));
        
        return response;
    }
}
