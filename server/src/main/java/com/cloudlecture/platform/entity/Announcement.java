package com.cloudlecture.platform.entity;

import java.time.LocalDateTime;

public class Announcement {
    private Long id;
    private Long courseId;
    private String title;
    private String content;
    private String priority;  // low, normal, high
    private LocalDateTime publishedAt;

    // 关联信息（用于查询结果）
    private String courseName;
    private String teacherName;

    public Announcement() {}

    public Announcement(Long courseId, String title, String content) {
        this.courseId = courseId;
        this.title = title;
        this.content = content;
        this.priority = "normal";
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCourseId() {
        return courseId;
    }

    public void setCourseId(Long courseId) {
        this.courseId = courseId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public LocalDateTime getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(LocalDateTime publishedAt) {
        this.publishedAt = publishedAt;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public String getTeacherName() {
        return teacherName;
    }

    public void setTeacherName(String teacherName) {
        this.teacherName = teacherName;
    }

    @Override
    public String toString() {
        return "Announcement{" +
                "id=" + id +
                ", courseId=" + courseId +
                ", title='" + title + '\'' +
                ", priority='" + priority + '\'' +
                '}';
    }
}
