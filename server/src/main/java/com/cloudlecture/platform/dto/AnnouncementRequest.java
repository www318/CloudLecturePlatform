package com.cloudlecture.platform.dto;

import lombok.Data;

@Data
public class AnnouncementRequest {
    private Long courseId;
    private String title;
    private String content;
    private String priority;
}
