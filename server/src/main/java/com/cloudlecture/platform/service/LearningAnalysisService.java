package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.*;
import com.cloudlecture.platform.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class LearningAnalysisService {

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private EnrollmentMapper enrollmentMapper;

    @Autowired
    private HomeworkMapper homeworkMapper;

    @Autowired
    private SubmissionMapper submissionMapper;

    @Autowired
    private GradeMapper gradeMapper;

    @Autowired
    private HistoryMapper historyMapper;

    /**
     * 获取学生学习概览
     */
    public Map<String, Object> getStudentOverview(Long userId) {
        Map<String, Object> overview = new HashMap<>();

        Student student = studentMapper.findByUserId(userId);
        if (student == null) {
            return overview;
        }

        // 选课数量
        List<Enrollment> enrollments = enrollmentMapper.findByStudentId(student.getId());
        int totalCourses = enrollments.size();
        int completedCourses = (int) enrollments.stream()
            .filter(e -> "completed".equals(e.getStatus()))
            .count();

        // 作业统计
        List<Homework> allHomework = homeworkMapper.findAll();
        List<Submission> submissions = submissionMapper.findByStudentId(student.getId());
        
        int totalHomework = allHomework.size();
        int completedHomework = submissions.size();
        double completionRate = totalHomework > 0 ? (double) completedHomework / totalHomework * 100 : 0;

        // 成绩统计
        List<Grade> grades = gradeMapper.findByStudentId(student.getId());
        double averageScore = grades.stream()
            .mapToDouble(g -> g.getScore() != null ? g.getScore().doubleValue() : 0)
            .average()
            .orElse(0);

        overview.put("totalCourses", totalCourses);
        overview.put("completedCourses", completedCourses);
        overview.put("totalHomework", totalHomework);
        overview.put("completedHomework", completedHomework);
        overview.put("completionRate", Math.round(completionRate * 100.0) / 100.0);
        overview.put("averageScore", Math.round(averageScore * 100.0) / 100.0);
        overview.put("totalGrades", grades.size());

        return overview;
    }

    /**
     * 获取学生学习趋势
     */
    public Map<String, Object> getLearningTrend(Long userId) {
        Map<String, Object> trend = new HashMap<>();

        Student student = studentMapper.findByUserId(userId);
        if (student == null) {
            return trend;
        }

        // 获取学生成绩按时间排序
        List<Grade> grades = gradeMapper.findByStudentId(student.getId());
        grades.sort(Comparator.comparing(Grade::getGradedAt, Comparator.nullsLast(Comparator.naturalOrder())));

        if (grades.size() < 2) {
            trend.put("trend", "stable");
            trend.put("message", "暂无足够数据进行趋势分析");
            return trend;
        }

        // 计算成绩趋势
        double firstScore = grades.get(0).getScore().doubleValue();
        double lastScore = grades.get(grades.size() - 1).getScore().doubleValue();
        double change = lastScore - firstScore;

        String trendType;
        if (change > 5) {
            trendType = "improving";
        } else if (change < -5) {
            trendType = "declining";
        } else {
            trendType = "stable";
        }

        // 计算平均变化率
        double avgChange = change / (grades.size() - 1);

        trend.put("trend", trendType);
        trend.put("change", Math.round(change * 100.0) / 100.0);
        trend.put("averageChange", Math.round(avgChange * 100.0) / 100.0);
        trend.put("firstScore", firstScore);
        trend.put("lastScore", lastScore);
        trend.put("totalGrades", grades.size());

        switch (trendType) {
            case "improving" -> trend.put("message", "成绩呈上升趋势，继续保持！");
            case "declining" -> trend.put("message", "成绩有所下滑，建议加强学习！");
            default -> trend.put("message", "成绩保持稳定");
        }

        return trend;
    }

    /**
     * 获取学习行为分析
     */
    public Map<String, Object> getLearningBehavior(Long userId) {
        Map<String, Object> behavior = new HashMap<>();

        Student student = studentMapper.findByUserId(userId);
        if (student == null) {
            return behavior;
        }

        // 获取学习历史
        List<History> historyList = historyMapper.findByUserId(userId);
        
        // 统计学习时长分布（按小时）
        Map<Integer, Long> hourlyDistribution = new HashMap<>();
        for (History history : historyList) {
            if (history.getCreatedAt() != null) {
                int hour = history.getCreatedAt().getHour();
                hourlyDistribution.put(hour, hourlyDistribution.getOrDefault(hour, 0L) + 1);
            }
        }

        // 找出最活跃的学习时间段
        int peakHour = hourlyDistribution.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse(0);

        // 统计本周学习天数
        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);
        long thisWeekDays = historyList.stream()
            .filter(h -> h.getCreatedAt() != null && h.getCreatedAt().isAfter(weekAgo))
            .map(h -> h.getCreatedAt().toLocalDate())
            .distinct()
            .count();

        // 作业提交时间分析
        List<Submission> submissions = submissionMapper.findByStudentId(student.getId());
        int onTimeCount = 0;
        int lateCount = 0;

        for (Submission submission : submissions) {
            if ("submitted".equals(submission.getStatus())) {
                onTimeCount++;
            } else if ("late".equals(submission.getStatus())) {
                lateCount++;
            }
        }

        behavior.put("totalLearningSessions", historyList.size());
        behavior.put("thisWeekDays", thisWeekDays);
        behavior.put("peakHour", peakHour);
        behavior.put("onTimeSubmission", onTimeCount);
        behavior.put("lateSubmission", lateCount);
        behavior.put("punctualityRate", onTimeCount + lateCount > 0 
            ? Math.round((double) onTimeCount / (onTimeCount + lateCount) * 100.0) 
            : 0);

        return behavior;
    }

    /**
     * 生成学情分析报告
     */
    public Map<String, Object> generateReport(Long userId) {
        Map<String, Object> report = new HashMap<>();

        // 基本概览
        report.put("overview", getStudentOverview(userId));
        
        // 学习趋势
        report.put("trend", getLearningTrend(userId));
        
        // 学习行为
        report.put("behavior", getLearningBehavior(userId));

        // 综合评价
        Map<String, Object> overview = (Map<String, Object>) report.get("overview");
        Map<String, Object> trend = (Map<String, Object>) report.get("trend");
        Map<String, Object> behavior = (Map<String, Object>) report.get("behavior");

        List<String> suggestions = new ArrayList<>();

        // 根据成绩给出建议
        double avgScore = overview.containsKey("averageScore") ? (double) overview.get("averageScore") : 0;
        if (avgScore < 60) {
            suggestions.add("成绩偏低，建议加强基础知识学习，多向老师请教");
        } else if (avgScore < 80) {
            suggestions.add("成绩良好，建议巩固知识点，尝试攻克难点");
        } else {
            suggestions.add("成绩优秀，请继续保持，并帮助其他同学");
        }

        // 根据趋势给出建议
        if (trend.containsKey("trend")) {
            String trendType = (String) trend.get("trend");
            if ("declining".equals(trendType)) {
                suggestions.add("成绩有下滑趋势，建议调整学习方法");
            }
        }

        // 根据行为给出建议
        if (behavior.containsKey("punctualityRate")) {
            int punctuality = (int) behavior.get("punctualityRate");
            if (punctuality < 80) {
                suggestions.add("作业提交及时性有待提高，注意截止日期");
            }
        }

        report.put("suggestions", suggestions);
        report.put("generatedAt", LocalDateTime.now().toString());

        return report;
    }

    /**
     * 获取班级学情统计（教师用）
     */
    public Map<String, Object> getClassStatistics(Long courseId) {
        Map<String, Object> stats = new HashMap<>();

        List<Enrollment> enrollments = enrollmentMapper.findByCourseId(courseId);
        List<Homework> homeworks = homeworkMapper.findByCourseId(courseId);

        List<Double> allScores = new ArrayList<>();
        int totalSubmissions = 0;
        int gradedCount = 0;

        for (Enrollment enrollment : enrollments) {
            Long studentId = enrollment.getStudentId();
            List<Submission> submissions = submissionMapper.findByStudentId(studentId);
            
            for (Submission submission : submissions) {
                if (submission.getStatus() != null && submission.getStatus().equals("graded")) {
                    Grade grade = gradeMapper.findBySubmissionId(submission.getId());
                    if (grade != null && grade.getScore() != null) {
                        allScores.add(grade.getScore().doubleValue());
                        gradedCount++;
                    }
                }
                totalSubmissions++;
            }
        }

        if (allScores.isEmpty()) {
            stats.put("averageScore", 0);
            stats.put("maxScore", 0);
            stats.put("minScore", 0);
            stats.put("submissionRate", 0);
        } else {
            double avg = allScores.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            stats.put("averageScore", Math.round(avg * 100.0) / 100.0);
            stats.put("maxScore", Collections.max(allScores));
            stats.put("minScore", Collections.min(allScores));
            stats.put("submissionRate", enrollments.size() * homeworks.size() > 0 
                ? Math.round((double) totalSubmissions / (enrollments.size() * homeworks.size()) * 100.0) 
                : 0);
        }

        stats.put("totalStudents", enrollments.size());
        stats.put("totalHomeworks", homeworks.size());
        stats.put("totalSubmissions", totalSubmissions);
        stats.put("gradedCount", gradedCount);

        return stats;
    }
}
