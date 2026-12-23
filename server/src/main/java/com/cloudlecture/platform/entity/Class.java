package com.cloudlecture.platform.entity;

import java.time.LocalDateTime;

public class Class {
    private Long id;
    private String name;
    private String description;
    private Long teacherId;
    private Integer studentCount;
    private String status;
    private String lectures;
    private String videos;
    private Long courseId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }
    public Integer getStudentCount() { return studentCount; }
    public void setStudentCount(Integer studentCount) { this.studentCount = studentCount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getLectures() { return lectures; }
    public void setLectures(String lectures) { this.lectures = lectures; }
    public String getVideos() { return videos; }
    public void setVideos(String videos) { this.videos = videos; }
    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
