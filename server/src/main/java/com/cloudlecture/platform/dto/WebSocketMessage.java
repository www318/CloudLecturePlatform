package com.cloudlecture.platform.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebSocketMessage {
    private String type;
    private String title;
    private String content;
    private Map<String, Object> data;
    private Long timestamp;

    public static WebSocketMessage of(String type, String title, String content) {
        return WebSocketMessage.builder()
            .type(type)
            .title(title)
            .content(content)
            .timestamp(Instant.now().toEpochMilli())
            .build();
    }

    public static WebSocketMessage of(String type, String title, String content, Map<String, Object> data) {
        return WebSocketMessage.builder()
            .type(type)
            .title(title)
            .content(content)
            .data(data)
            .timestamp(Instant.now().toEpochMilli())
            .build();
    }
}
