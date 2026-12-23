package com.cloudlecture.platform.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.*;

@Controller
public class DocumentConverterController {

    @Value("${file.upload-path:./uploads/}")
    private String uploadDir;

    private static final String SOFFICE_PATH = "/Applications/LibreOffice.app/Contents/MacOS/soffice";
    private static final String CONVERT_DIR = "/tmp/lecture-convert";
    private static final Map<String, Future<String>> convertTasks = new ConcurrentHashMap<>();

    static {
        try {
            Files.createDirectories(Paths.get(CONVERT_DIR));
        } catch (IOException e) {
            System.err.println("[DocumentConverter] Failed to create convert dir: " + e.getMessage());
        }
    }

    @PostMapping("/convert/office-to-pdf")
    @ResponseBody
    public ResponseEntity<?> convertToPdf(@RequestBody Map<String, String> request) {
        String fileUrl = request.get("fileUrl");
        if (fileUrl == null || fileUrl.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "缺少文件URL"));
        }

        String taskId = UUID.randomUUID().toString().substring(0, 8);
        System.out.println("[DocumentConverter] Starting conversion task " + taskId + ": " + fileUrl);

        Future<String> future = Executors.newSingleThreadExecutor().submit(() -> {
            return convertFile(fileUrl, taskId);
        });

        convertTasks.put(taskId, future);

        Map<String, Object> result = new HashMap<>();
        result.put("taskId", taskId);
        result.put("status", "processing");
        result.put("message", "转换中，请稍候...");
        return ResponseEntity.ok(result);
    }

    @GetMapping("/convert/status/{taskId}")
    @ResponseBody
    public ResponseEntity<?> getStatus(@PathVariable String taskId) {
        Future<String> future = convertTasks.get(taskId);
        if (future == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "任务不存在"));
        }

        if (future.isDone()) {
            try {
                String pdfUrl = future.get();
                Map<String, Object> result = new HashMap<>();
                result.put("status", "completed");
                result.put("pdfUrl", pdfUrl);
                convertTasks.remove(taskId);
                return ResponseEntity.ok(result);
            } catch (Exception e) {
                convertTasks.remove(taskId);
                return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
            }
        } else {
            return ResponseEntity.ok(Map.of(
                "status", "processing",
                "message", "转换中..."
            ));
        }
    }

    @GetMapping("/convert/download/{fileName}")
    @ResponseBody
    public ResponseEntity<?> downloadPdf(@PathVariable String fileName) throws IOException {
        Path file = Paths.get(CONVERT_DIR, fileName);
        if (!Files.exists(file)) {
            return ResponseEntity.notFound().build();
        }

        String contentType = Files.probeContentType(file);
        if (contentType == null) contentType = "application/pdf";

        return ResponseEntity.ok()
            .contentType(org.springframework.http.MediaType.parseMediaType(contentType))
            .header("Content-Disposition", "inline; filename=\"" + fileName + "\"")
            .body(Files.readAllBytes(file));
    }

    private String convertFile(String fileUrl, String taskId) throws Exception {
        String fileName = extractObjectName(fileUrl);
        String ext = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();

        if (!Arrays.asList("ppt", "pptx", "doc", "docx", "xls", "xlsx").contains(ext)) {
            throw new Exception("不支持的文件格式: " + ext);
        }

        Path inputFile = Paths.get(CONVERT_DIR, taskId + "-" + fileName);
        Path outputFile = Paths.get(CONVERT_DIR, taskId + "-" + fileName.substring(0, fileName.lastIndexOf(".")) + ".pdf");

        String type = extractFileType(fileUrl);
        Path sourceFile = Paths.get(uploadDir, type, fileName).normalize();
        System.out.println("[DocumentConverter] Downloading: " + fileName + " from " + sourceFile);
        downloadFromMinio(fileName, inputFile.toString());

        System.out.println("[DocumentConverter] Converting with LibreOffice...");
        ProcessBuilder pb = new ProcessBuilder(
            SOFFICE_PATH,
            "--headless",
            "--convert-to", "pdf",
            "--outdir", CONVERT_DIR,
            inputFile.toString()
        );
        pb.redirectErrorStream(true);

        Process p = pb.start();
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
        }
        int exitCode = p.waitFor();
        System.out.println("[DocumentConverter] LibreOffice exit code: " + exitCode);

        if (!Files.exists(outputFile)) {
            System.out.println("[DocumentConverter] Conversion output:\n" + output);
            throw new Exception("转换失败，输出文件不存在");
        }

        String pdfUrl = "/api/convert/download/" + outputFile.getFileName().toString();
        System.out.println("[DocumentConverter] Success: " + pdfUrl);
        return pdfUrl;
    }

    private String extractObjectName(String url) {
        if (url == null || url.isEmpty()) return "unknown";

        if (url.contains("/download/")) {
            String afterDownload = url.substring(url.lastIndexOf("/download/") + "/download/".length());
            int paramIdx = afterDownload.indexOf('?');
            if (paramIdx > 0) {
                afterDownload = afterDownload.substring(0, paramIdx);
            }
            String[] parts = afterDownload.split("/");
            if (parts.length >= 2) {
                return parts[parts.length - 1];
            }
            return afterDownload;
        }

        int idx = url.lastIndexOf("/");
        if (idx >= 0 && idx < url.length() - 1) {
            String name = url.substring(idx + 1);
            int paramIdx = name.indexOf('?');
            if (paramIdx > 0) {
                name = name.substring(0, paramIdx);
            }
            return name;
        }
        return "unknown";
    }

    private void downloadFromMinio(String objectName, String savePath) throws Exception {
        String type = extractFileType(objectName);
        Path sourceFile = Paths.get(uploadDir, type, objectName).normalize();

        if (!Files.exists(sourceFile)) {
            throw new Exception("文件不存在: " + sourceFile);
        }

        try (InputStream is = Files.newInputStream(sourceFile);
             FileOutputStream fos = new FileOutputStream(savePath)) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = is.read(buffer)) != -1) {
                fos.write(buffer, 0, len);
            }
        }
    }

    private String extractFileType(String filename) {
        if (filename.contains("/")) {
            String[] parts = filename.split("/");
            for (String part : parts) {
                if (part.matches("^(homework|lecture|avatar|document)$")) {
                    return part;
                }
            }
        }
        return "lecture";
    }
}
