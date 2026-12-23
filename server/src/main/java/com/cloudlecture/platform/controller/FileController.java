package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.security.RequiresRole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/files")
public class FileController {

    @Value("${file.upload-path:./uploads/}")
    private String uploadDir;

    private static final String[] ALLOWED_TYPES = {
        "homework", "lecture", "avatar", "document"
    };

    @PostMapping("/upload")
    @RequiresRole({"admin", "teacher", "student"})
    public ResponseEntity<?> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "type", defaultValue = "homework") String type,
            HttpServletRequest request) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(createErrorResponse("文件不能为空"));
        }

        try {
            File directory = new File(uploadDir, type);
            if (!directory.exists()) {
                directory.mkdirs();
            }

            String originalFilename = file.getOriginalFilename();
            String extension = getFileExtension(originalFilename);
            String filename = UUID.randomUUID().toString() + extension;

            Path filePath = Paths.get(directory.getAbsolutePath(), filename);
            Files.write(filePath, file.getBytes());

            String baseUrl = request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort() + request.getContextPath();
            String fileUrl = baseUrl + "/files/download/" + type + "/" + filename;

            Map<String, Object> response = new HashMap<>();
            response.put("filename", filename);
            response.put("originalFilename", originalFilename);
            response.put("fileUrl", fileUrl);
            response.put("size", file.getSize());
            return ResponseEntity.ok(response);
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(createErrorResponse("文件上传失败: " + e.getMessage()));
        }
    }

    @GetMapping("/download/{type}/{filename}")
    public ResponseEntity<Object> downloadFile(
            @PathVariable String type,
            @PathVariable String filename,
            @RequestParam(required = false) String token,
            @RequestParam(required = false, defaultValue = "") String name) {
        // Validate type and filename to prevent path traversal
        if (!isValidType(type)) {
            return ResponseEntity.badRequest().body(Map.of("error", "无效的文件类型"));
        }
        if (!isValidFilename(filename)) {
            return ResponseEntity.badRequest().body(Map.of("error", "无效的文件名"));
        }

        try {
            File directory = new File(uploadDir, type);
            Path filePath = Paths.get(directory.getAbsolutePath(), filename).normalize();

            Path uploadPath = Paths.get(uploadDir, type).toAbsolutePath().normalize();

            if (!filePath.startsWith(uploadPath)) {
                return ResponseEntity.badRequest().body(Map.of("error", "非法访问"));
            }

            if (!Files.exists(filePath)) {
                return ResponseEntity.notFound().build();
            }

            byte[] fileContent = Files.readAllBytes(filePath);

            String extension = getFileExtension(filename);
            String contentType = getContentType(extension);

            HttpHeaders headers = new HttpHeaders();
            // Use provided name for download, fallback to filename
            String downloadName = name.isEmpty() ? filename : name;
            // URL encode the filename to support Chinese characters
            String encodedName = java.net.URLEncoder.encode(downloadName, java.nio.charset.StandardCharsets.UTF_8.toString());
            headers.add("Content-Disposition", "attachment; filename=\"" + encodedName + "\"");
            headers.add("Content-Type", contentType);

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(fileContent);
        } catch (IOException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/delete/{type}/{filename}")
    @RequiresRole({"admin", "teacher", "student"})
    public ResponseEntity<?> deleteFile(
            @PathVariable String type,
            @PathVariable String filename) {
        // Validate type and filename to prevent path traversal
        if (!isValidType(type)) {
            Map<String, Object> errorResponse = createErrorResponse("无效的文件类型");
            return ResponseEntity.badRequest().body(errorResponse);
        }
        if (!isValidFilename(filename)) {
            Map<String, Object> errorResponse = createErrorResponse("无效的文件名");
            return ResponseEntity.badRequest().body(errorResponse);
        }

        try {
            File directory = new File(uploadDir, type);
            // Normalize path to prevent directory traversal
            Path filePath = Paths.get(directory.getAbsolutePath()).resolve(filename).normalize();

            // Ensure resolved path is still within upload directory
            Path uploadPath = Paths.get(uploadDir).resolve(type).normalize();
            if (!filePath.startsWith(uploadPath)) {
                Map<String, Object> errorResponse = createErrorResponse("非法访问");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            Files.deleteIfExists(filePath);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "删除成功");
            return ResponseEntity.ok(response);
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(createErrorResponse("文件删除失败: " + e.getMessage()));
        }
    }

    private String getFileExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return "";
        }
        int lastDotIndex = filename.lastIndexOf(".");
        if (lastDotIndex > 0 && lastDotIndex < filename.length() - 1) {
            return filename.substring(lastDotIndex);
        }
        return "";
    }

    private String getContentType(String extension) {
        if (extension == null) {
            return "application/octet-stream";
        }
        switch (extension.toLowerCase()) {
            case ".pdf":
                return "application/pdf";
            case ".jpg":
            case ".jpeg":
                return "image/jpeg";
            case ".png":
                return "image/png";
            case ".gif":
                return "image/gif";
            case ".txt":
                return "text/plain";
            case ".doc":
            case ".docx":
                return "application/msword";
            case ".xls":
            case ".xlsx":
                return "application/vnd.ms-excel";
            case ".ppt":
            case ".pptx":
                return "application/vnd.ms-powerpoint";
            case ".zip":
                return "application/zip";
            case ".mp4":
                return "video/mp4";
            case ".mp3":
                return "audio/mpeg";
            case ".java":
                return "text/x-java-source";
            case ".py":
                return "text/x-python";
            case ".js":
                return "application/javascript";
            case ".json":
                return "application/json";
            case ".xml":
                return "application/xml";
            case ".html":
                return "text/html";
            case ".css":
                return "text/css";
            case ".md":
                return "text/markdown";
            default:
                return "application/octet-stream";
        }
    }

    /**
     * Validate file type against allowed types
     */
    private boolean isValidType(String type) {
        if (type == null || type.isEmpty()) {
            return false;
        }
        for (String allowedType : ALLOWED_TYPES) {
            if (allowedType.equals(type)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Validate filename to prevent directory traversal and path injection attacks
     */
    private boolean isValidFilename(String filename) {
        if (filename == null || filename.isEmpty()) {
            return false;
        }
        // Prevent directory traversal
        if (filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            return false;
        }
        // Prevent null byte injection
        if (filename.contains("\0")) {
            return false;
        }
        // Allow only safe characters (letters, numbers, dots, hyphens, underscores, UUID format)
        if (!filename.matches("[a-zA-Z0-9._-]+")) {
            return false;
        }
        return true;
    }

    /**
     * 创建错误响应 Map
     */
    private Map<String, Object> createErrorResponse(String error) {
        Map<String, Object> response = new HashMap<>();
        response.put("error", error);
        return response;
    }
}
