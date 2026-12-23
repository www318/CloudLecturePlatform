package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.Course;
import com.cloudlecture.platform.entity.Grade;
import com.cloudlecture.platform.entity.Homework;
import com.cloudlecture.platform.entity.Submission;
import com.cloudlecture.platform.mapper.CourseMapper;
import com.cloudlecture.platform.mapper.GradeMapper;
import com.cloudlecture.platform.mapper.HomeworkMapper;
import com.cloudlecture.platform.mapper.StudentMapper;
import com.cloudlecture.platform.mapper.SubmissionMapper;
import com.cloudlecture.platform.mapper.TeacherMapper;
import com.cloudlecture.platform.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GradeService {

    private static final Logger logger = LoggerFactory.getLogger(GradeService.class);

    @Autowired
    private GradeMapper gradeMapper;

    @Autowired
    private SubmissionMapper submissionMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private HomeworkMapper homeworkMapper;

    @Autowired
    private CourseMapper courseMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private WebSocketService webSocketService;

    // ============ 成绩管理 ============

    @Transactional
    public Grade gradeSubmission(Long submissionId, BigDecimal score, String comment, Long teacherUserId) {
        // 检查提交是否存在
        Submission submission = submissionMapper.findById(submissionId);
        if (submission == null) {
            throw new RuntimeException("提交不存在");
        }

        // 检查是否已经评分
        Grade existing = gradeMapper.findBySubmissionId(submissionId);
        if (existing != null) {
            throw new RuntimeException("该作业已经评分");
        }

        // 获取教师信息
        com.cloudlecture.platform.entity.Teacher teacher = teacherMapper.findByUserId(teacherUserId);
        if (teacher == null) {
            throw new RuntimeException("教师不存在");
        }

        // 获取作业信息
        Homework homework = homeworkMapper.findById(submission.getHomeworkId());
        if (homework == null) {
            throw new RuntimeException("作业不存在");
        }

        // 获取课程信息
        Course course = courseMapper.findById(homework.getCourseId());
        if (course == null) {
            throw new RuntimeException("课程不存在");
        }

        // 验证权限：教师只能评分自己课程的提交
        if (!course.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限评分：您不是该课程的授课教师");
        }

        // 验证分数范围 (0-100)
        if (score != null && (score.compareTo(BigDecimal.ZERO) < 0 || score.compareTo(new BigDecimal(100)) > 0)) {
            throw new RuntimeException("分数必须在0-100之间");
        }

        Grade grade = new Grade(submissionId, score, teacher.getId());
        grade.setComment(comment);
        gradeMapper.insert(grade);

        // 更新提交状态为已批改，同时更新分数和评语
        submission.setStatus("graded");
        submission.setScore(score);
        submission.setComment(comment);
        submissionMapper.update(submission);

        // 通知学生成绩已发布
        try {
            // submission.getStudentId() 是学生记录ID(student表中的id)，需要查找对应的userId
            com.cloudlecture.platform.entity.Student student = studentMapper.findById(submission.getStudentId());
            if (student != null && student.getUserId() != null) {
                String studentUsername = userMapper.findUsernameById(student.getUserId());
                if (studentUsername != null) {
                    // 获取评分教师信息
                    com.cloudlecture.platform.entity.Teacher gradingTeacher = teacherMapper.findByUserId(teacherUserId);
                    String teacherAvatar = gradingTeacher != null && gradingTeacher.getAvatar() != null ? gradingTeacher.getAvatar() : "";
                    String teacherName = gradingTeacher != null && gradingTeacher.getName() != null ? gradingTeacher.getName() : "老师";
                    
                    webSocketService.notifyGradePublished(
                        studentUsername,
                        student.getUserId(),
                        homework.getId(),
                        homework.getTitle(),
                        score != null ? score.intValue() : 0,
                        teacherAvatar,
                        teacherName
                    );
                    logger.info("成绩发布通知已发送给学生: {}, userId: {}", studentUsername, student.getUserId());
                }
            } else {
                logger.warn("找不到学生记录或userId: submission.studentId={}", submission.getStudentId());
            }
        } catch (Exception e) {
            logger.error("发送成绩通知失败: {}", e.getMessage());
        }

        return grade;
    }

    @Transactional
    public Grade updateGrade(Long id, BigDecimal score, String comment) {
        Grade grade = gradeMapper.findById(id);
        if (grade == null) {
            throw new RuntimeException("成绩不存在");
        }

        if (score != null) {
            grade.setScore(score);
        }
        if (comment != null) {
            grade.setComment(comment);
        }

        gradeMapper.update(grade);
        return gradeMapper.findById(id);
    }

    public Grade getGradeById(Long id) {
        return gradeMapper.findById(id);
    }

    public Grade getGradeBySubmissionId(Long submissionId) {
        return gradeMapper.findBySubmissionId(submissionId);
    }

    public List<Grade> getCourseGrades(Long courseId) {
        return gradeMapper.findByCourseId(courseId);
    }

    public List<Grade> getStudentGrades(Long studentUserId) {
        com.cloudlecture.platform.entity.Student student = studentMapper.findByUserId(studentUserId);
        if (student == null) {
            return List.of();
        }
        return gradeMapper.findByStudentId(student.getId());
    }

    public List<Grade> getAllGrades() {
        return gradeMapper.findAll();
    }

    // ============ 成绩统计 ============

    public Map<String, Object> getCourseGradeStats(Long courseId) {
        List<Grade> grades = gradeMapper.findByCourseId(courseId);

        if (grades.isEmpty()) {
            Map<String, Object> stats = new HashMap<>();
            stats.put("courseId", courseId);
            stats.put("totalSubmissions", 0);
            stats.put("gradedSubmissions", 0);
            stats.put("averageScore", 0.0);
            stats.put("maxScore", 0.0);
            stats.put("minScore", 0.0);
            stats.put("passRate", 0.0);
            return stats;
        }

        double sum = 0;
        double max = 0;
        double min = 100;
        int passCount = 0;

        for (Grade grade : grades) {
            double score = grade.getScore().doubleValue();
            sum += score;
            if (score > max) max = score;
            if (score < min) min = score;
            if (score >= 60) passCount++;
        }

        Map<String, Object> stats = new HashMap<>();
        stats.put("courseId", courseId);
        stats.put("totalSubmissions", grades.size());
        stats.put("gradedSubmissions", grades.size());
        stats.put("averageScore", sum / grades.size());
        stats.put("maxScore", max);
        stats.put("minScore", min);
        stats.put("passRate", (double) passCount / grades.size() * 100);

        return stats;
    }

    public Map<String, Object> getStudentGradeStats(Long studentUserId) {
        com.cloudlecture.platform.entity.Student student = studentMapper.findByUserId(studentUserId);
        if (student == null) {
            throw new RuntimeException("学生不存在");
        }

        List<Grade> grades = gradeMapper.findByStudentId(student.getId());

        if (grades.isEmpty()) {
            Map<String, Object> stats = new HashMap<>();
            stats.put("studentId", student.getId());
            stats.put("totalGrades", 0);
            stats.put("averageScore", 0.0);
            stats.put("maxScore", 0.0);
            stats.put("minScore", 0.0);
            return stats;
        }

        double sum = 0;
        double max = 0;
        double min = 100;

        for (Grade grade : grades) {
            double score = grade.getScore().doubleValue();
            sum += score;
            if (score > max) max = score;
            if (score < min) min = score;
        }

        Map<String, Object> stats = new HashMap<>();
        stats.put("studentId", student.getId());
        stats.put("totalGrades", grades.size());
        stats.put("averageScore", sum / grades.size());
        stats.put("maxScore", max);
        stats.put("minScore", min);

        return stats;
    }

    @Transactional
    public void deleteGrade(Long id) {
        Grade grade = gradeMapper.findById(id);
        if (grade == null) {
            throw new RuntimeException("成绩不存在");
        }
        gradeMapper.deleteById(id);
    }

    // ============ 直接批改作业（更新 submission 表的分数和评论）============

    @Transactional
    public Submission gradeSubmissionDirect(Long submissionId, BigDecimal score, String comment, Long teacherUserId) {
        System.out.println("[GradeService] 开始批改 submissionId=" + submissionId + ", score=" + score + ", teacherUserId=" + teacherUserId);
        
        // 检查提交是否存在
        Submission submission = submissionMapper.findById(submissionId);
        if (submission == null) {
            throw new RuntimeException("提交不存在");
        }
        System.out.println("[GradeService] 找到提交: " + submission);

        // 获取作业信息
        Homework homework = homeworkMapper.findById(submission.getHomeworkId());
        if (homework == null) {
            throw new RuntimeException("作业不存在");
        }
        System.out.println("[GradeService] 作业信息: " + homework.getTitle() + ", maxScore=" + homework.getMaxScore());

        // 获取课程信息
        Course course = courseMapper.findById(homework.getCourseId());
        if (course == null) {
            throw new RuntimeException("课程不存在");
        }

        // 获取教师信息
        com.cloudlecture.platform.entity.Teacher teacher = teacherMapper.findByUserId(teacherUserId);
        if (teacher == null) {
            throw new RuntimeException("教师不存在");
        }
        System.out.println("[GradeService] 教师ID: " + teacher.getId() + ", 课程教师ID: " + course.getTeacherId());

        // 验证权限：教师只能评分自己课程的提交
        if (!course.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限评分：您不是该课程的授课教师");
        }

        // 验证分数（如果提供了分数）
        int maxScore = homework.getMaxScore() != null ? homework.getMaxScore() : 100;
        System.out.println("[GradeService] 满分: " + maxScore + ", 分数: " + score);
        if (score != null) {
            if (score.compareTo(java.math.BigDecimal.ZERO) < 0) {
                throw new RuntimeException("分数不能为负数");
            }
            if (score.compareTo(new java.math.BigDecimal(maxScore)) > 0) {
                throw new RuntimeException("分数不能超过满分 " + maxScore + " 分");
            }
        }
        System.out.println("[GradeService] 分数验证通过，准备更新数据库");

        // 直接更新 submission 表的分数和评论
        System.out.println("[GradeService] 调用 updateScoreAndComment, submissionId=" + submissionId + 
            ", score=" + score + ", comment=" + comment);
        int updateCount = submissionMapper.updateScoreAndComment(submissionId, score, comment);
        System.out.println("[GradeService] 数据库更新完成, 影响行数: " + updateCount);
        
        if (updateCount != 1) {
            System.out.println("[GradeService] WARNING: 更新行数不为1!");
        }
        
        // 验证更新结果
        Submission verifyResult = submissionMapper.findById(submissionId);
        System.out.println("[GradeService] 验证更新结果: id=" + verifyResult.getId() + 
            ", status=" + verifyResult.getStatus() + 
            ", score=" + verifyResult.getScore() +
            ", homeworkId=" + verifyResult.getHomeworkId() +
            ", studentId=" + verifyResult.getStudentId());
            
        // 额外检查：查询其他 homework 的 submission 状态
        List<Submission> allSubmissions = submissionMapper.findAll();
        System.out.println("[GradeService] 数据库中所有 submissions 数量: " + allSubmissions.size());
        for (Submission s : allSubmissions) {
            if ("graded".equals(s.getStatus())) {
                System.out.println("[GradeService] 发现graded的submission: id=" + s.getId() + 
                    ", homeworkId=" + s.getHomeworkId() + 
                    ", studentId=" + s.getStudentId() +
                    ", score=" + s.getScore());
            }
        }

        // 更新后的提交信息
        System.out.println("[GradeService] 查询更新后的提交信息");
        Submission result = submissionMapper.findById(submissionId);
        System.out.println("[GradeService] 查询结果: " + result);
        return result;
    }
}
