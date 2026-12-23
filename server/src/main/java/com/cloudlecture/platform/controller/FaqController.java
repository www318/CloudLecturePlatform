package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.Faq;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.FaqService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/faq")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class FaqController {

    @Autowired
    private FaqService faqService;

    /**
     * 智能问答接口
     * 学生/教师输入问题，返回最匹配的答案
     */
    @PostMapping("/ask")
    public Map<String, Object> askQuestion(@RequestBody Map<String, String> request) {
        String question = request.get("question");
        String role = request.get("role");
        return faqService.smartSearch(question, role);
    }

    /**
     * 获取FAQ列表（热门问题）
     */
    @GetMapping("/hot")
    public Map<String, Object> getHotFaqs(@RequestParam(defaultValue = "10") int limit) {
        List<Faq> faqs = faqService.getHotFaqs(limit);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "success");
        result.put("data", faqs);
        return result;
    }

    /**
     * 获取所有FAQ
     */
    @GetMapping
    public Map<String, Object> getAllFaqs() {
        List<Faq> faqs = faqService.getAllFaqs();
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "success");
        result.put("data", faqs);
        return result;
    }

    /**
     * 按分类获取FAQ
     */
    @GetMapping("/category/{category}")
    public Map<String, Object> getFaqsByCategory(@PathVariable String category) {
        List<Faq> faqs = faqService.getFaqsByCategory(category);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "success");
        result.put("data", faqs);
        return result;
    }

    /**
     * 获取分类列表
     */
    @GetMapping("/categories")
    public Map<String, Object> getCategories() {
        List<Map<String, Object>> categories = faqService.getCategories();
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "success");
        result.put("data", categories);
        return result;
    }

    /**
     * 获取FAQ详情
     */
    @GetMapping("/{id}")
    public Map<String, Object> getFaqById(@PathVariable Long id) {
        Faq faq = faqService.getFaqById(id);
        Map<String, Object> result = new HashMap<>();
        if (faq != null) {
            faqService.incrementViewCount(id);
            result.put("code", 200);
            result.put("message", "success");
            result.put("data", faq);
        } else {
            result.put("code", 404);
            result.put("message", "FAQ不存在");
            result.put("data", null);
        }
        return result;
    }

    /**
     * 评价FAQ是否有帮助
     */
    @PostMapping("/{id}/feedback")
    public Map<String, Object> feedback(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> request) {
        Boolean isUseful = request.get("isUseful");
        
        if (isUseful != null && isUseful) {
            faqService.incrementUsefulCount(id);
        } else {
            faqService.incrementNotUsefulCount(id);
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "感谢您的反馈");
        return result;
    }

    // ========== 管理接口 ==========

    /**
     * 创建FAQ（教师/管理员）
     */
    @PostMapping
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> createFaq(
            @RequestBody Faq faq,
            @RequestAttribute("userId") Long userId) {
        faq.setCreatorId(userId);
        Faq created = faqService.createFaq(faq);
        
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "创建成功");
        result.put("data", created);
        return result;
    }

    /**
     * 更新FAQ（教师/管理员）
     */
    @PutMapping("/{id}")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> updateFaq(
            @PathVariable Long id,
            @RequestBody Faq faq) {
        Faq updated = faqService.updateFaq(id, faq);
        
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "更新成功");
        result.put("data", updated);
        return result;
    }

    /**
     * 删除FAQ（教师/管理员）
     */
    @DeleteMapping("/{id}")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> deleteFaq(@PathVariable Long id) {
        faqService.deleteFaq(id);
        
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "删除成功");
        return result;
    }
}
