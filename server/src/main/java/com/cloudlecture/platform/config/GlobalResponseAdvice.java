package com.cloudlecture.platform.config;

import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
public class GlobalResponseAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body,
                                  MethodParameter returnType,
                                  MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request,
                                  ServerHttpResponse response) {

        String path = request.getURI().getPath();

        // 排除登录、注册、退出接口
        if (path.contains("/auth/login") ||
            path.contains("/auth/register") ||
            path.contains("/auth/logout")) {
            return body;
        }

        // 排除文件下载接口
        if (path.contains("/files/download") || path.contains("/convert/download")) {
            return body;
        }

        // 排除模板下载接口
        if (path.contains("/template")) {
            return body;
        }

        // 如果是字节数组（文件下载），直接返回
        if (body instanceof byte[]) {
            return body;
        }

        // 如果是字符串，直接返回
        if (body instanceof String) {
            return body;
        }

        // 如果已经是统一响应格式 (包含data和message字段)，直接返回
        if (body instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) body;
            // 如果已经有data字段，说明已经处理过
            if (map.containsKey("data")) {
                return body;
            }
            // 如果有code或error字段，也直接返回
            if (map.containsKey("code") || map.containsKey("error")) {
                return body;
            }
            // 如果包含list字段（列表响应），直接返回
            if (map.containsKey("list")) {
                return body;
            }
        }

        // 统一响应格式：{code: 200, message: "success", data: ...}
        Map<String, Object> result = new HashMap<>();
        result.put("code", HttpStatus.OK.value());
        result.put("message", "success");
        result.put("data", body);

        return result;
    }
}
