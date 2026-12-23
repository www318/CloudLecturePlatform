package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.Faq;
import com.cloudlecture.platform.mapper.FaqMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.Arrays;
import java.util.stream.Collectors;

@Service
public class FaqService {

    @Autowired
    private FaqMapper faqMapper;

    public Faq createFaq(Faq faq) {
        faq.setStatus("active");
        faqMapper.insert(faq);
        return faq;
    }

    public Faq updateFaq(Long id, Faq faq) {
        faq.setId(id);
        faqMapper.update(faq);
        return faqMapper.findById(id);
    }

    public void deleteFaq(Long id) {
        faqMapper.deleteById(id);
    }

    public Faq getFaqById(Long id) {
        return faqMapper.findById(id);
    }

    public List<Faq> getAllFaqs() {
        return faqMapper.findAll();
    }

    public List<Faq> getFaqsByCategory(String category) {
        return faqMapper.findByCategory(category);
    }

    public List<Faq> getHotFaqs(int limit) {
        return faqMapper.findHotFaqs(limit);
    }

    public List<Map<String, Object>> getCategories() {
        return faqMapper.getCategories();
    }

    public void incrementViewCount(Long id) {
        faqMapper.incrementViewCount(id);
    }

    public void incrementUsefulCount(Long id) {
        faqMapper.incrementUsefulCount(id);
    }

    public void incrementNotUsefulCount(Long id) {
        faqMapper.incrementNotUsefulCount(id);
    }

    /**
     * 智能问答核心算法
     * 1. 分词处理
     * 2. 关键词提取
     * 3. 相似度计算
     * 4. 返回最佳匹配结果
     * @param question 用户问题
     * @param role 用户角色 (student/teacher)
     */
    public Map<String, Object> smartSearch(String question, String role) {
        Map<String, Object> result = new HashMap<>();
        
        if (question == null || question.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "请输入问题");
            return result;
        }

        // 1. 预处理问题
        String processedQuestion = preprocessQuestion(question);
        
        // 2. 提取关键词
        List<String> keywords = extractKeywords(processedQuestion);
        
        // 3. 获取所有FAQ并根据角色过滤
        List<Faq> allFaqs = filterFaqsByRole(faqMapper.findAll(), role);
        
        // 4. 计算每个FAQ的匹配得分
        List<Map<String, Object>> scoredFaqs = new ArrayList<>();
        for (Faq faq : allFaqs) {
            double score = calculateSimilarity(processedQuestion, faq, keywords);
            if (score > 0) {
                Map<String, Object> item = new HashMap<>();
                item.put("faq", faq);
                item.put("score", score);
                item.put("matchType", getMatchType(score));
                scoredFaqs.add(item);
            }
        }
        
        // 5. 按得分排序
        scoredFaqs.sort((a, b) -> Double.compare((Double) b.get("score"), (Double) a.get("score")));
        
        // 6. 返回结果
        if (scoredFaqs.isEmpty()) {
            result.put("success", true);
            result.put("message", "未找到相关问题");
            result.put("question", question);
            result.put("keywords", keywords);
            result.put("recommendations", getDefaultRecommendationsByRole(role));
            result.put("canAskHuman", true);
        } else {
            // 增加查看次数
            Faq bestMatch = (Faq) scoredFaqs.get(0).get("faq");
            faqMapper.incrementViewCount(bestMatch.getId());
            
            result.put("success", true);
            result.put("question", question);
            result.put("keywords", keywords);
            result.put("bestMatch", scoredFaqs.get(0).get("faq"));
            result.put("matchScore", scoredFaqs.get(0).get("score"));
            result.put("matchType", scoredFaqs.get(0).get("matchType"));
            
            // 返回前5个推荐
            List<Faq> recommendations = scoredFaqs.stream()
                .limit(5)
                .map(m -> (Faq) m.get("faq"))
                .collect(Collectors.toList());
            result.put("recommendations", recommendations);
            
            // 判断是否需要人工介入
            double bestScore = (Double) scoredFaqs.get(0).get("score");
            result.put("canAskHuman", bestScore < 0.3);
        }
        
        return result;
    }
    
    /**
     * 根据角色过滤FAQ
     */
    private List<Faq> filterFaqsByRole(List<Faq> faqs, String role) {
        if (role == null || role.isEmpty()) {
            return faqs;
        }
        
        // 角色对应的分类
        List<String> allowedCategories;
        if ("teacher".equals(role)) {
            // 教师：课程、作业、通用
            allowedCategories = Arrays.asList("course", "homework", "general");
        } else {
            // 学生：账号、课程、作业、通用
            allowedCategories = Arrays.asList("account", "course", "homework", "general");
        }
        
        return faqs.stream()
            .filter(faq -> allowedCategories.contains(faq.getCategory()))
            .collect(Collectors.toList());
    }
    
    /**
     * 根据角色获取默认推荐
     */
    private List<Faq> getDefaultRecommendationsByRole(String role) {
        List<Faq> all = faqMapper.findHotFaqs(10);
        return filterFaqsByRole(all, role);
    }

    /**
     * 预处理问题
     */
    private String preprocessQuestion(String question) {
        return question.toLowerCase().trim()
            .replace("？", "?")
            .replace("！", "!")
            .replace("。", ".")
            .replace("，", ",")
            .replace("...", "");
    }

    /**
     * 提取关键词
     * 使用简单的规则：长度>=2的连续字符
     */
    private List<String> extractKeywords(String text) {
        List<String> keywords = new ArrayList<>();
        
        // 停用词
        Set<String> stopWords = new HashSet<>(Arrays.asList(
            "如何", "怎么", "怎样", "什么", "哪个", "哪里", "为什么", "多少",
            "how", "what", "where", "why", "can", "could", "would",
            "请", "帮我", "告诉我", "我想", "需要", "要", "请", "能"
        ));
        
        // 简单分词：按常见分隔符分割
        String[] parts = text.split("[,\\s\\?\\!\\.，。？兄弟姐妹老师学生]");
        for (String part : parts) {
            part = part.trim();
            if (part.length() >= 2 && !stopWords.contains(part)) {
                keywords.add(part);
            }
        }
        
        // 如果没有提取到关键词，返回原问题作为关键词
        if (keywords.isEmpty()) {
            keywords.add(text);
        }
        
        return keywords;
    }

    /**
     * 计算相似度得分
     */
    private double calculateSimilarity(String question, Faq faq, List<String> keywords) {
        double score = 0.0;
        
        // 1. 问题完全匹配
        if (faq.getQuestion().toLowerCase().contains(question)) {
            score += 1.0;
        }
        
        // 2. 关键词匹配
        String questionLower = question.toLowerCase();
        String answerLower = faq.getAnswer() != null ? faq.getAnswer().toLowerCase() : "";
        String keywordsStr = faq.getKeywords() != null ? faq.getKeywords().toLowerCase() : "";
        
        for (String keyword : keywords) {
            // 问题中包含关键词
            if (questionLower.contains(keyword)) {
                score += 0.3;
            }
            // 答案中包含关键词
            if (answerLower.contains(keyword)) {
                score += 0.2;
            }
            // 预设关键词中包含
            if (keywordsStr.contains(keyword)) {
                score += 0.25;
            }
        }
        
        // 3. 常见问题模式匹配
        score += matchCommonPatterns(questionLower, faq);
        
        // 4. 查看次数作为权重（热门问题优先）
        if (faq.getViewCount() != null && faq.getViewCount() > 100) {
            score += 0.1;
        }
        
        // 归一化到0-1之间
        return Math.min(score / 2.0, 1.0);
    }

    /**
     * 匹配常见问题模式
     */
    private double matchCommonPatterns(String question, Faq faq) {
        double score = 0.0;
        
        // 定义常见模式
        Map<String, String[]> patterns = new HashMap<>();
        patterns.put("account", new String[]{"登录", "注册", "密码", "账号", "账号", "找回", "修改密码", "忘记密码"});
        patterns.put("course", new String[]{"课程", "选课", "学习", "讲义", "视频", "下载", "报名"});
        patterns.put("homework", new String[]{"作业", "提交", "截止", "逾期", "迟到", "批改", "评分"});
        
        String category = faq.getCategory();
        if (category != null && patterns.containsKey(category)) {
            for (String pattern : patterns.get(category)) {
                if (question.contains(pattern)) {
                    score += 0.15;
                }
            }
        }
        
        return score;
    }

    /**
     * 获取匹配类型描述
     */
    private String getMatchType(double score) {
        if (score >= 0.8) {
            return "完全匹配";
        } else if (score >= 0.5) {
            return "高度相似";
        } else if (score >= 0.3) {
            return "可能相关";
        } else {
            return "建议参考";
        }
    }

    /**
     * 获取默认推荐
     */
    private List<Faq> getDefaultRecommendations() {
        return faqMapper.findHotFaqs(5);
    }
}
