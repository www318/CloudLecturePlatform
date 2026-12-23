package com.cloudlecture.platform.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Lecture {
    private Long id;
    private Long courseId;
    private Long categoryId;
    private String courseName;
    private String title;
    private String content;
    private String fileUrl;
    private String type;
    private String originalFilename;
    private String videosJson;
    private List<VideoInfo> videos;
    private Integer viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String status; // pending, approved, rejected
    private Long approvedBy;
    private LocalDateTime approvedAt;
    private String rejectReason;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
    public String getVideosJson() { return videosJson; }
    public void setVideosJson(String videosJson) { 
        this.videosJson = videosJson; 
        this.videos = parseVideos(videosJson);
    }
    public List<VideoInfo> getVideos() { 
        if (videos == null && videosJson != null) {
            videos = parseVideos(videosJson);
        }
        return videos != null ? videos : new ArrayList<>();
    }
    public void setVideos(List<VideoInfo> videos) { 
        this.videos = videos; 
        this.videosJson = null;
    }
    private List<VideoInfo> parseVideos(String json) {
        if (json == null || json.isEmpty()) return new ArrayList<>();
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            return mapper.readValue(json, mapper.getTypeFactory().constructCollectionType(List.class, VideoInfo.class));
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
    public Integer getViewCount() { return viewCount; }
    public void setViewCount(Integer viewCount) { this.viewCount = viewCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getApprovedBy() { return approvedBy; }
    public void setApprovedBy(Long approvedBy) { this.approvedBy = approvedBy; }
    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }
    public String getRejectReason() { return rejectReason; }
    public void setRejectReason(String rejectReason) { this.rejectReason = rejectReason; }

    public static class VideoInfo {
        private String videoUrl;
        private String videoType;
        private String originalFilename;

        public String getVideoUrl() { return videoUrl; }
        public void setVideoUrl(String videoUrl) { this.videoUrl = videoUrl; }
        public String getVideoType() { return videoType; }
        public void setVideoType(String videoType) { this.videoType = videoType; }
        public String getOriginalFilename() { return originalFilename; }
        public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
    }
}
