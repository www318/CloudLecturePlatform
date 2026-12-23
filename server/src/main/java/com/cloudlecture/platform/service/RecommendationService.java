package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.*;
import com.cloudlecture.platform.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RecommendationService {

    @Autowired
    private CourseMapper courseMapper;

    @Autowired
    private EnrollmentMapper enrollmentMapper;

    @Autowired
    private LectureMapper lectureMapper;

    @Autowired
    private HomeworkMapper homeworkMapper;

    @Autowired
    private SubmissionMapper submissionMapper;

    @Autowired
    private FavoriteMapper favoriteMapper;

    @Autowired
    private StudentMapper studentMapper;

    /**
     * 获取课程推荐
     * 基于用户选课历史和热门课程
     */
    public List<Map<String, Object>> recommendCourses(Long userId, int limit) {
        List<Map<String, Object>> recommendations = new ArrayList<>();

        Student student = studentMapper.findByUserId(userId);
        if (student == null) {
            return recommendations;
        }

        // 获取学生已选课程
        List<Enrollment> enrollments = enrollmentMapper.findByStudentId(student.getId());
        Set<Long> enrolledCourseIds = enrollments.stream()
            .map(Enrollment::getCourseId)
            .collect(Collectors.toSet());

        // 获取所有已发布课程
        List<Course> allCourses = courseMapper.findAll();
        List<Course> availableCourses = allCourses.stream()
            .filter(c -> "published".equals(c.getStatus()))
            .filter(c -> !enrolledCourseIds.contains(c.getId()))
            .collect(Collectors.toList());

        // 计算每门课程的推荐得分
        for (Course course : availableCourses) {
            double score = calculateCourseScore(course, student.getId(), enrolledCourseIds);
            
            Map<String, Object> rec = new HashMap<>();
            rec.put("course", course);
            rec.put("score", Math.round(score * 100.0) / 100.0);
            rec.put("reason", getCourseRecommendReason(course));
            recommendations.add(rec);
        }

        // 按得分排序
        recommendations.sort((a, b) -> Double.compare(
            (Double) b.get("score"),
            (Double) a.get("score")
        ));

        return recommendations.stream().limit(limit).collect(Collectors.toList());
    }

    /**
     * 计算课程推荐得分
     */
    private double calculateCourseScore(Course course, Long studentId, Set<Long> enrolledCourseIds) {
        double score = 0.0;

        // 1. 课程质量分（基于选课人数）
        List<Enrollment> enrollmentList = enrollmentMapper.findByCourseId(course.getId());
        int enrollmentCount = enrollmentList.size();
        score += Math.min(enrollmentCount * 2, 30);

        // 2. 内容丰富度分（作业数量）
        List<Homework> homeworks = homeworkMapper.findByCourseId(course.getId());
        score += homeworks.size() * 3;

        // 3. 讲义数量
        List<Lecture> lectures = lectureMapper.findByCourseId(course.getId());
        score += lectures.size() * 2;

        // 4. 热门标签加成
        if (course.getName() != null) {
            String name = course.getName().toLowerCase();
            if (name.contains("java") || name.contains("python") || name.contains("ai") || name.contains("web")) {
                score += 15;
            }
        }

        return score;
    }

    /**
     * 获取推荐原因
     */
    private String getCourseRecommendReason(Course course) {
        List<String> reasons = new ArrayList<>();
        
        if (course.getName() != null) {
            reasons.add("热门课程");
        }
        
        List<Homework> homeworks = homeworkMapper.findByCourseId(course.getId());
        if (!homeworks.isEmpty()) {
            reasons.add("作业丰富");
        }
        
        List<Lecture> lectures = lectureMapper.findByCourseId(course.getId());
        if (!lectures.isEmpty()) {
            reasons.add("讲义完善");
        }

        return reasons.isEmpty() ? "推荐学习" : String.join("，", reasons);
    }

    /**
     * 获取讲义推荐
     * 基于用户学习历史和收藏
     */
    public List<Map<String, Object>> recommendLectures(Long userId, int limit) {
        List<Map<String, Object>> recommendations = new ArrayList<>();

        Student student = studentMapper.findByUserId(userId);
        if (student == null) {
            return recommendations;
        }

        // 获取学生已收藏的讲义
        List<Favorite> favorites = favoriteMapper.findByUserId(userId);
        Set<Long> favoriteLectureIds = favorites.stream()
            .map(Favorite::getLectureId)
            .collect(Collectors.toSet());

        // 获取学生已学习的讲义（通过历史记录）
        // 这里简化处理，推荐热门讲义
        List<Lecture> allLectures = lectureMapper.findAll();
        List<Lecture> availableLectures = allLectures.stream()
            .filter(l -> "approved".equals(l.getStatus()))
            .filter(l -> !favoriteLectureIds.contains(l.getId()))
            .collect(Collectors.toList());

        // 按查看次数排序
        availableLectures.sort((a, b) -> {
            int viewA = a.getViewCount() != null ? a.getViewCount() : 0;
            int viewB = b.getViewCount() != null ? b.getViewCount() : 0;
            return Integer.compare(viewB, viewA);
        });

        for (Lecture lecture : availableLectures) {
            Map<String, Object> rec = new HashMap<>();
            rec.put("lecture", lecture);
            rec.put("reason", "热门讲义");
            recommendations.add(rec);
        }

        return recommendations.stream().limit(limit).collect(Collectors.toList());
    }

    /**
     * 获取作业推荐
     * 推荐学生未完成的作业
     */
    public List<Map<String, Object>> recommendHomework(Long userId) {
        List<Map<String, Object>> recommendations = new ArrayList<>();

        Student student = studentMapper.findByUserId(userId);
        if (student == null) {
            return recommendations;
        }

        // 获取学生已选课程
        List<Enrollment> enrollments = enrollmentMapper.findByStudentId(student.getId());
        Set<Long> enrolledCourseIds = enrollments.stream()
            .map(Enrollment::getCourseId)
            .collect(Collectors.toSet());

        // 获取学生已提交的作业
        List<Submission> submissions = submissionMapper.findByStudentId(student.getId());
        Set<Long> submittedHomeworkIds = submissions.stream()
            .map(Submission::getHomeworkId)
            .collect(Collectors.toSet());

        // 找出未完成的作业
        for (Long courseId : enrolledCourseIds) {
            List<Homework> homeworks = homeworkMapper.findByCourseId(courseId);
            for (Homework homework : homeworks) {
                if (!submittedHomeworkIds.contains(homework.getId())) {
                    Map<String, Object> rec = new HashMap<>();
                    rec.put("homework", homework);
                    
                    // 检查是否逾期
                    if (homework.getDeadline() != null && 
                        homework.getDeadline().isBefore(java.time.LocalDateTime.now())) {
                        rec.put("status", "expired");
                        rec.put("reason", "已逾期");
                    } else {
                        rec.put("status", "pending");
                        rec.put("reason", "待完成");
                    }
                    recommendations.add(rec);
                }
            }
        }

        // 按截止时间排序
        recommendations.sort((a, b) -> {
            Homework h1 = (Homework) a.get("homework");
            Homework h2 = (Homework) b.get("homework");
            if (h1.getDeadline() == null && h2.getDeadline() == null) return 0;
            if (h1.getDeadline() == null) return 1;
            if (h2.getDeadline() == null) return -1;
            return h1.getDeadline().compareTo(h2.getDeadline());
        });

        return recommendations;
    }

    /**
     * 获取每日学习推荐
     */
    public Map<String, Object> getDailyRecommendation(Long userId) {
        Map<String, Object> daily = new HashMap<>();

        // 待完成作业
        List<Map<String, Object>> homeworkRecs = recommendHomework(userId);
        List<Map<String, Object>> pendingHomework = homeworkRecs.stream()
            .filter(r -> "pending".equals(r.get("status")))
            .limit(3)
            .collect(Collectors.toList());

        // 推荐课程
        List<Map<String, Object>> courseRecs = recommendCourses(userId, 3);

        // 推荐讲义
        List<Map<String, Object>> lectureRecs = recommendLectures(userId, 5);

        daily.put("pendingHomework", pendingHomework);
        daily.put("recommendedCourses", courseRecs);
        daily.put("recommendedLectures", lectureRecs);
        daily.put("date", java.time.LocalDate.now().toString());

        return daily;
    }
}
