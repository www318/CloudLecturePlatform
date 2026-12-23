package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.Course;
import com.cloudlecture.platform.entity.Homework;
import com.cloudlecture.platform.entity.Submission;
import com.cloudlecture.platform.entity.Teacher;
import com.cloudlecture.platform.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Service
public class HomeworkService {

    @Autowired
    private HomeworkMapper homeworkMapper;

    @Autowired
    private SubmissionMapper submissionMapper;

    @Autowired
    private CourseMapper courseMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private WebSocketService webSocketService;

    // ============ 作业管理 ============

    public Homework createHomework(Homework homework) {
        homeworkMapper.insert(homework);
        return homework;
    }

    public Homework getHomeworkById(Long id) {
        return homeworkMapper.findById(id);
    }

    public List<Homework> getAllHomework() {
        return homeworkMapper.findAll();
    }

    public List<Homework> getCourseHomework(Long courseId) {
        return homeworkMapper.findByCourseId(courseId);
    }

    public Homework updateHomework(Long id, Homework homework) {
        homework.setId(id);
        homeworkMapper.update(homework);
        return homeworkMapper.findById(id);
    }

    public void deleteHomework(Long id) {
        homeworkMapper.deleteById(id);
    }

    // ============ 作业提交管理 ============

    @Transactional
    public Submission submitHomework(Long homeworkId, Long studentUserId, String content, String fileUrl, String imageUrls, String attachmentUrls, String originalAttachmentNames) {
        // 检查作业是否存在
        Homework homework = homeworkMapper.findById(homeworkId);
        if (homework == null) {
            throw new RuntimeException("作业不存在");
        }

        // 检查学生是否存在
        com.cloudlecture.platform.entity.Student student = studentMapper.findByUserId(studentUserId);
        if (student == null) {
            throw new RuntimeException("学生不存在");
        }

        // 检查是否已提交
        Submission existing = submissionMapper.findByHomeworkIdAndStudentId(homeworkId, student.getId());
        if (existing != null) {
            // 如果已批改，不允许重新提交
            if ("graded".equals(existing.getStatus())) {
                throw new RuntimeException("作业已批改，无法重新提交");
            }
            // 更新已存在的提交（重新提交）
            return updateSubmission(existing.getId(), content, fileUrl, imageUrls, attachmentUrls, originalAttachmentNames);
        }

        // 检查是否逾期（只有设置了截止日期才检查）
        LocalDateTime now = LocalDateTime.now();
        String status = "submitted";
        if (homework.getDeadline() != null && now.isAfter(homework.getDeadline())) {
            status = "late";
        }

        Submission submission = new Submission(homeworkId, student.getId());
        submission.setContent(content);

        // 设置附件URL（支持多个，用逗号分隔）
        if (attachmentUrls != null && !attachmentUrls.isEmpty()) {
            submission.setAttachmentUrls(attachmentUrls);
        }

        // 设置原始文件名
        if (originalAttachmentNames != null && !originalAttachmentNames.isEmpty()) {
            submission.setOriginalAttachmentNames(originalAttachmentNames);
        }

        // 如果有图片URL
        if (imageUrls != null && !imageUrls.isEmpty()) {
            submission.setImageUrls(imageUrls);
        }

        // 设置fileUrl作为附件链接（兼容旧数据）
        if (fileUrl != null && !fileUrl.isEmpty()) {
            submission.setFileUrl(fileUrl);
        }

        submission.setStatus(status);
        submission.setSubmittedAt(now);

        submissionMapper.insert(submission);

        // 通知老师有新的作业提交
        try {
            Course course = courseMapper.findById(homework.getCourseId());
            if (course != null && course.getTeacherId() != null) {
                com.cloudlecture.platform.entity.Teacher teacher = teacherMapper.findById(course.getTeacherId());
                if (teacher != null && teacher.getUserId() != null) {
                    String teacherUsername = userMapper.findUsernameById(teacher.getUserId());
                    if (teacherUsername != null) {
                        // 获取学生信息用于显示头像
                        String studentAvatar = student.getAvatar() != null ? student.getAvatar() : "";
                        String studentName = student.getName() != null ? student.getName() : "学生";
                        
                        webSocketService.notifyHomeworkSubmitted(
                            teacherUsername,
                            teacher.getUserId(),
                            student.getId(),
                            homework.getTitle(),
                            course.getName(),
                            studentAvatar,
                            studentName
                        );
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("发送作业提交通知失败: " + e.getMessage());
        }

        return submission;
    }

    /**
     * 更新提交（用于重新提交）
     */
    @Transactional
    public Submission updateSubmission(Long submissionId, String content, String fileUrl, String imageUrls, String attachmentUrls, String originalAttachmentNames) {
        Submission submission = submissionMapper.findById(submissionId);
        if (submission == null) {
            throw new RuntimeException("提交记录不存在");
        }

        // 如果已批改，不允许更新
        if ("graded".equals(submission.getStatus())) {
            throw new RuntimeException("作业已批改，无法重新提交");
        }

        // 更新内容
        submission.setContent(content);

        // 更新附件URL
        if (attachmentUrls != null && !attachmentUrls.isEmpty()) {
            submission.setAttachmentUrls(attachmentUrls);
        } else {
            submission.setAttachmentUrls(null);
        }

        // 更新原始文件名
        if (originalAttachmentNames != null && !originalAttachmentNames.isEmpty()) {
            submission.setOriginalAttachmentNames(originalAttachmentNames);
        } else {
            submission.setOriginalAttachmentNames(null);
        }

        // 更新图片URL
        if (imageUrls != null && !imageUrls.isEmpty()) {
            submission.setImageUrls(imageUrls);
        } else {
            submission.setImageUrls(null);
        }

        // 更新fileUrl
        if (fileUrl != null && !fileUrl.isEmpty()) {
            submission.setFileUrl(fileUrl);
        } else {
            submission.setFileUrl(null);
        }

        // 重置成绩和评论（重新提交后需要重新批改）
        submission.setScore(null);
        submission.setComment(null);

        submissionMapper.update(submission);
        return submission;
    }

    public Submission getSubmissionById(Long id) {
        return submissionMapper.findById(id);
    }

    public List<Submission> getStudentSubmissions(Long studentUserId) {
        com.cloudlecture.platform.entity.Student student = studentMapper.findByUserId(studentUserId);
        if (student == null) {
            return List.of();
        }
        return submissionMapper.findByStudentId(student.getId());
    }

    public List<Submission> getHomeworkSubmissions(Long homeworkId) {
        return submissionMapper.findByHomeworkIdWithGrades(homeworkId);
    }

    public int countSubmissions(Long homeworkId) {
        return submissionMapper.countByHomeworkId(homeworkId);
    }

    // ============ 获取学生待提交作业列表 ============

    public List<Homework> getPendingHomework(Long studentUserId) {
        com.cloudlecture.platform.entity.Student student = studentMapper.findByUserId(studentUserId);
        if (student == null) {
            return List.of();
        }

        List<Homework> allHomework = homeworkMapper.findAllWithCourseInfo();
        List<Submission> submissions = submissionMapper.findByStudentId(student.getId());

        // 找出已提交的作业ID
        java.util.Set<Long> submittedIds = new java.util.HashSet<>();
        for (Submission s : submissions) {
            submittedIds.add(s.getHomeworkId());
        }

        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        return allHomework.stream()
            .filter(h -> !submittedIds.contains(h.getId()))
            .filter(h -> h.getDeadline() == null || h.getDeadline().isAfter(now))
            .toList();
    }

    // ============ 获取学生已提交作业详情 ============

    /**
     * 获取学生已提交作业的详细信息，包括提交的内容
     */
    public List<Map<String, Object>> getStudentSubmittedHomework(Long studentUserId) {
        com.cloudlecture.platform.entity.Student student = studentMapper.findByUserId(studentUserId);
        if (student == null) {
            return List.of();
        }

        List<Submission> submissions = submissionMapper.findByStudentId(student.getId());

        return submissions.stream().map(submission -> {
            Map<String, Object> item = new java.util.HashMap<>();

            // 获取作业信息
            Homework homework = homeworkMapper.findById(submission.getHomeworkId());
            if (homework != null) {
                item.put("id", homework.getId());
                item.put("homeworkId", homework.getId()); // 确保 homeworkId 和 id 一致
                item.put("title", homework.getTitle());
                item.put("courseName", homework.getCourseName());
                item.put("deadline", homework.getDeadline());
                item.put("description", homework.getDescription());
                // 老师的参考材料（多个）
                item.put("teacherImageUrls", homework.getImageUrls());
                item.put("teacherAttachmentUrls", homework.getAttachmentUrls());
                item.put("teacherAttachmentOriginalNames", homework.getAttachmentOriginalNames());
                // 兼容旧字段
                item.put("attachmentUrl", homework.getAttachmentUrls());
                item.put("attachmentOriginalName", homework.getAttachmentOriginalNames());
            } else {
                item.put("id", submission.getHomeworkId());
                item.put("homeworkId", submission.getHomeworkId());
                item.put("title", "未知作业");
                item.put("courseName", "未知课程");
                item.put("deadline", "");
                item.put("description", "");
            }

            // 添加提交信息
            item.put("status", submission.getStatus());
            item.put("submittedAt", submission.getSubmittedAt());
            item.put("homeworkId", submission.getHomeworkId()); // 添加 homeworkId 用于前端匹配

            // 添加学生提交的内容
            item.put("submissionId", submission.getId());
            item.put("submissionContent", submission.getContent());
            item.put("imageUrls", submission.getImageUrls());
            item.put("attachmentUrls", submission.getAttachmentUrls());
            item.put("originalAttachmentNames", submission.getOriginalAttachmentNames());

            // 成绩信息
            item.put("score", submission.getScore());
            item.put("comment", submission.getComment());

            return item;
        }).toList();
    }
}
