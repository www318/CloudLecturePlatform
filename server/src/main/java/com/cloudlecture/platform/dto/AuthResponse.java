package com.cloudlecture.platform.dto;

import lombok.Data;

@Data
public class AuthResponse {
    private String token;
    private String type = "Bearer";
    private UserInfo user;

    @Data
    public static class UserInfo {
        private Long id;
        private String username;
        private String name;
        private String role;
        private String avatar;
        private Integer level;
    }
}
