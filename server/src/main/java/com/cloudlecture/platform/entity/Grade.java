package com.cloudlecture.platform.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Grade {
    private Long id;
    private Long submissionId;
    private BigDecimal score;
    private String comment;
    private Long gradedBy;
    private LocalDateTime gradedAt;

    // 关联信息（用于查询结果）
    private String homeworkTitle;
    private String courseName;
    private String studentName;

    public Grade() {}

    public Grade(Long submissionId, BigDecimal score, Long gradedBy) {
        this.submissionId = submissionId;
        this.score = score;
        this.gradedBy = gradedBy;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(Long submissionId) {
        this.submissionId = submissionId;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public Long getGradedBy() {
        return gradedBy;
    }

    public void setGradedBy(Long gradedBy) {
        this.gradedBy = gradedBy;
    }

    public LocalDateTime getGradedAt() {
        return gradedAt;
    }

    public void setGradedAt(LocalDateTime gradedAt) {
        this.gradedAt = gradedAt;
    }

    public String getHomeworkTitle() {
        return homeworkTitle;
    }

    public void setHomeworkTitle(String homeworkTitle) {
        this.homeworkTitle = homeworkTitle;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    @Override
    public String toString() {
        return "Grade{" +
                "id=" + id +
                ", submissionId=" + submissionId +
                ", score=" + score +
                ", studentName='" + studentName + '\'' +
                '}';
    }
}
