package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.Submission;
import com.cloudlecture.platform.mapper.SubmissionMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class SimilarityService {

    @Autowired
    private SubmissionMapper submissionMapper;

    /**
     * 计算两段文本的相似度
     * 使用词频向量 + 余弦相似度算法
     */
    public double calculateSimilarity(String text1, String text2) {
        if (text1 == null || text2 == null || text1.isEmpty() || text2.isEmpty()) {
            return 0.0;
        }

        // 1. 分词
        List<String> words1 = tokenize(text1);
        List<String> words2 = tokenize(text2);

        if (words1.isEmpty() || words2.isEmpty()) {
            return 0.0;
        }

        // 2. 计算词频
        Map<String, Integer> freq1 = getWordFrequency(words1);
        Map<String, Integer> freq2 = getWordFrequency(words2);

        // 3. 构建词向量
        Set<String> allWords = new HashSet<>(freq1.keySet());
        allWords.addAll(freq2.keySet());

        List<String> wordList = new ArrayList<>(allWords);
        double[] vector1 = new double[wordList.size()];
        double[] vector2 = new double[wordList.size()];

        for (int i = 0; i < wordList.size(); i++) {
            vector1[i] = freq1.getOrDefault(wordList.get(i), 0);
            vector2[i] = freq2.getOrDefault(wordList.get(i), 0);
        }

        // 4. 计算余弦相似度
        return cosineSimilarity(vector1, vector2) * 100;
    }

    /**
     * 简单分词
     */
    private List<String> tokenize(String text) {
        // 转为小写
        text = text.toLowerCase();
        // 去除标点符号，用空格分隔
        text = text.replaceAll("[，。？！、；：''\"\",.!?;:\'\"()（）]", " ");
        // 分词
        String[] words = text.split("\\s+");
        
        // 停用词
        Set<String> stopWords = new HashSet<>(Arrays.asList(
            "的", "了", "是", "在", "我", "有", "和", "就", "不", "人",
            "都", "一", "一个", "上", "也", "很", "到", "说", "要", "去",
            "你", "会", "着", "没有", "看", "好", "自己", "这", "那", "他",
            "the", "a", "an", "is", "are", "was", "were", "be", "been", "being",
            "have", "has", "had", "do", "does", "did", "will", "would", "could", "should"
        ));

        List<String> result = new ArrayList<>();
        for (String word : words) {
            word = word.trim();
            if (word.length() >= 2 && !stopWords.contains(word)) {
                result.add(word);
            }
        }
        return result;
    }

    /**
     * 计算词频
     */
    private Map<String, Integer> getWordFrequency(List<String> words) {
        Map<String, Integer> frequency = new HashMap<>();
        for (String word : words) {
            frequency.put(word, frequency.getOrDefault(word, 0) + 1);
        }
        return frequency;
    }

    /**
     * 计算余弦相似度
     */
    private double cosineSimilarity(double[] vector1, double[] vector2) {
        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;

        for (int i = 0; i < vector1.length; i++) {
            dotProduct += vector1[i] * vector2[i];
            norm1 += vector1[i] * vector1[i];
            norm2 += vector2[i] * vector2[i];
        }

        if (norm1 == 0 || norm2 == 0) {
            return 0.0;
        }

        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    /**
     * 检测作业相似度
     * @param homeworkId 作业ID
     * @param threshold 阈值，默认50%
     * @return 疑似重复的提交对列表
     */
    public List<Map<String, Object>> detectPlagiarism(Long homeworkId, double threshold) {
        List<Submission> submissions = submissionMapper.findByHomeworkId(homeworkId);
        List<Map<String, Object>> results = new ArrayList<>();

        // 比较所有提交对
        for (int i = 0; i < submissions.size(); i++) {
            for (int j = i + 1; j < submissions.size(); j++) {
                Submission s1 = submissions.get(i);
                Submission s2 = submissions.get(j);

                String content1 = s1.getContent() != null ? s1.getContent() : "";
                String content2 = s2.getContent() != null ? s2.getContent() : "";

                double similarity = calculateSimilarity(content1, content2);

                if (similarity >= threshold) {
                    Map<String, Object> result = new HashMap<>();
                    result.put("submission1", s1);
                    result.put("submission2", s2);
                    result.put("similarityScore", Math.round(similarity * 100.0) / 100.0);
                    result.put("status", similarity >= 70 ? "high" : "medium");
                    results.add(result);
                }
            }
        }

        // 按相似度排序
        results.sort((a, b) -> Double.compare(
            (Double) b.get("similarityScore"),
            (Double) a.get("similarityScore")
        ));

        return results;
    }

    /**
     * 检测单个提交的相似度
     */
    public double checkSubmissionSimilarity(Long submissionId) {
        Submission current = submissionMapper.findById(submissionId);
        if (current == null || current.getContent() == null) {
            return 0.0;
        }

        List<Submission> submissions = submissionMapper.findByHomeworkId(current.getHomeworkId());
        double maxSimilarity = 0.0;

        for (Submission other : submissions) {
            if (!other.getId().equals(submissionId) && other.getContent() != null) {
                double similarity = calculateSimilarity(current.getContent(), other.getContent());
                if (similarity > maxSimilarity) {
                    maxSimilarity = similarity;
                }
            }
        }

        return Math.round(maxSimilarity * 100.0) / 100.0;
    }
}
