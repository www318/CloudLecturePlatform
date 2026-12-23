package com.cloudlecture.platform.dto;

import lombok.Data;
import java.util.Map;

@Data
public class ForumPostSearchResult {
    private Long id;
    private Long userId;
    private String title;
    private String content;
    private String category;
    private String tags;
    private Integer viewCount;
    private Integer likeCount;
    private Integer replyCount;
    private String status;
    private Integer isTop;
    private Integer isEssence;
    private String createdAt;
    private String updatedAt;
    private String username;
    private String userAvatar;
    private String userRole;
    private Map<String, Object> highlight;
}
