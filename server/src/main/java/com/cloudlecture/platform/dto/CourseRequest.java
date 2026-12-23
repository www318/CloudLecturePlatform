package com.cloudlecture.platform.dto;

import lombok.Data;

@Data
public class CourseRequest {
    private String name;
    private String description;
    private String coverImage;
    private Integer maxStudents;
}
