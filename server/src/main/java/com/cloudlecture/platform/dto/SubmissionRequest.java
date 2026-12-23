package com.cloudlecture.platform.dto;

import lombok.Data;

@Data
public class SubmissionRequest {
    private String content;
    private String fileUrl;
    private String imageUrls;      // 图片URL，多个用逗号分隔
    private String attachmentUrls; // 附件URL，多个用逗号分隔
    private String originalAttachmentNames; // 原始文件名，多个用逗号分隔
}
