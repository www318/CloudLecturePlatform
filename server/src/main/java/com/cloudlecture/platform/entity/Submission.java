package com.cloudlecture.platform.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Submission {
    private Long id;
    private Long homeworkId;
    private Long studentId;
    private String content;
    private String fileUrl;
    private String imageUrls;  // 图片URL，多个用逗号分隔
    private String attachmentUrls; // 附件URL，多个用逗号分隔（支持ZIP、RAR、PDF、DOC、DOCX）
    private String originalAttachmentNames; // 原始文件名，多个用逗号分隔
    private String status;  // submitted, graded, late
    private LocalDateTime submittedAt;

    // 关联信息（用于查询结果）
    private String homeworkTitle;
    private String homeworkDescription;
    private LocalDateTime homeworkDeadline;
    private String studentName;

    // 成绩信息
    private BigDecimal score;
    private String comment;
    private String gradedBy;

    public Submission() {}

    public Submission(Long homeworkId, Long studentId) {
        this.homeworkId = homeworkId;
        this.studentId = studentId;
        this.status = "submitted";
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getHomeworkId() {
        return homeworkId;
    }

    public void setHomeworkId(Long homeworkId) {
        this.homeworkId = homeworkId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl) {
        this.fileUrl = fileUrl;
    }

    public String getImageUrls() {
        return imageUrls;
    }

    public void setImageUrls(String imageUrls) {
        this.imageUrls = imageUrls;
    }

    public String getAttachmentUrls() {
        return attachmentUrls;
    }

    public void setAttachmentUrls(String attachmentUrls) {
        this.attachmentUrls = attachmentUrls;
    }

    public String getOriginalAttachmentNames() {
        return originalAttachmentNames;
    }

    public void setOriginalAttachmentNames(String originalAttachmentNames) {
        this.originalAttachmentNames = originalAttachmentNames;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String getHomeworkTitle() {
        return homeworkTitle;
    }

    public void setHomeworkTitle(String homeworkTitle) {
        this.homeworkTitle = homeworkTitle;
    }

    public String getHomeworkDescription() {
        return homeworkDescription;
    }

    public void setHomeworkDescription(String homeworkDescription) {
        this.homeworkDescription = homeworkDescription;
    }

    public LocalDateTime getHomeworkDeadline() {
        return homeworkDeadline;
    }

    public void setHomeworkDeadline(LocalDateTime homeworkDeadline) {
        this.homeworkDeadline = homeworkDeadline;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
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

    public String getGradedBy() {
        return gradedBy;
    }

    public void setGradedBy(String gradedBy) {
        this.gradedBy = gradedBy;
    }

    @Override
    public String toString() {
        return "Submission{" +
                "id=" + id +
                ", homeworkId=" + homeworkId +
                ", studentId=" + studentId +
                ", status='" + status + '\'' +
                '}';
    }
}
