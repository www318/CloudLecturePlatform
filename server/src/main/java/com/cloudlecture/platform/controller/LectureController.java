package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.config.CurrentUser;
import com.cloudlecture.platform.entity.Annotation;
import com.cloudlecture.platform.entity.Comment;
import com.cloudlecture.platform.entity.Course;
import com.cloudlecture.platform.entity.Lecture;
import com.cloudlecture.platform.entity.Teacher;
import com.cloudlecture.platform.entity.VideoNote;
import com.cloudlecture.platform.mapper.AnnotationMapper;
import com.cloudlecture.platform.mapper.CommentMapper;
import com.cloudlecture.platform.mapper.CourseMapper;
import com.cloudlecture.platform.mapper.LectureMapper;
import com.cloudlecture.platform.mapper.TeacherMapper;
import com.cloudlecture.platform.mapper.VideoNoteMapper;
import com.cloudlecture.platform.service.LectureService;
import com.cloudlecture.platform.util.PdfTextExtractor;
import io.minio.MinioClient;
import io.minio.RemoveObjectArgs;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.IndexRequest;
import com.cloudlecture.platform.service.MessageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/lectures")
public class LectureController {

    private final LectureService lectureService;
    private final LectureMapper lectureMapper;
    private final AnnotationMapper annotationMapper;
    private final VideoNoteMapper videoNoteMapper;
    private final CommentMapper commentMapper;
    private final TeacherMapper teacherMapper;
    private final CourseMapper courseMapper;
    private final ObjectMapper objectMapper;
    private final PdfTextExtractor pdfTextExtractor;
    private final MinioClient minioClient;
    private final ElasticsearchClient elasticsearchClient;
    private final MessageService messageService;

    public LectureController(LectureService lectureService, LectureMapper lectureMapper,
                             AnnotationMapper annotationMapper, VideoNoteMapper videoNoteMapper,
                             CommentMapper commentMapper, TeacherMapper teacherMapper,
                             CourseMapper courseMapper, ObjectMapper objectMapper,
                             PdfTextExtractor pdfTextExtractor, MinioClient minioClient,
                             ElasticsearchClient elasticsearchClient, MessageService messageService) {
        this.lectureService = lectureService;
        this.lectureMapper = lectureMapper;
        this.annotationMapper = annotationMapper;
        this.videoNoteMapper = videoNoteMapper;
        this.commentMapper = commentMapper;
        this.teacherMapper = teacherMapper;
        this.courseMapper = courseMapper;
        this.objectMapper = objectMapper;
        this.pdfTextExtractor = pdfTextExtractor;
        this.minioClient = minioClient;
        this.elasticsearchClient = elasticsearchClient;
        this.messageService = messageService;
    }

    @GetMapping
    public ResponseEntity<?> getLectures(@RequestParam(required = false) Long courseId,
                                         @RequestParam(required = false) String q,
                                         @RequestParam(required = false) String sort,
                                         @RequestParam(required = false) Integer page,
                                         @RequestParam(required = false) Integer limit,
                                         @RequestAttribute(value = "role", required = false) String role) {
        List<Lecture> lectures;
        if (courseId != null) {
            lectures = lectureService.getLecturesByCourseId(courseId);
        } else if (q != null && !q.isEmpty()) {
            lectures = lectureService.searchLectures(q);
        } else {
            lectures = lectureService.getAllLectures();
        }

        List<Map<String, Object>> lectureList = new ArrayList<>();
        for (Lecture lecture : lectures) {
            // Students can only see approved lectures
            // Teachers and admins can see all lectures
            if (!"approved".equals(lecture.getStatus()) && (role == null || "student".equals(role))) {
                continue;
            }
            
            Map<String, Object> item = new HashMap<>();
            item.put("id", lecture.getId());
            item.put("name", lecture.getTitle());
            item.put("title", lecture.getTitle());
            item.put("description", lecture.getContent());
            item.put("content", lecture.getContent());
            item.put("fileUrl", lecture.getFileUrl());
            item.put("type", lecture.getType());
            item.put("originalFilename", lecture.getOriginalFilename());
            item.put("videos", lecture.getVideos());
            item.put("viewCount", lecture.getViewCount() != null ? lecture.getViewCount() : 0);

            // Get teacher info through course
            if (lecture.getCourseId() != null) {
                Course course = courseMapper.findById(lecture.getCourseId());
                if (course != null) {
                    item.put("courseId", course.getId());
                    item.put("courseName", course.getName());
                    if (course.getTeacherId() != null) {
                        Teacher teacher = teacherMapper.findByUserId(course.getTeacherId());
                        if (teacher != null) {
                            item.put("teacherName", teacher.getName());
                            item.put("teacherAvatar", teacher.getAvatar());
                        }
                    }
                }
            }

            // Use actual status from database
            item.put("studentCount", 10 + (lecture.getId() * 7) % 100);
            item.put("status", lecture.getStatus());

            lectureList.add(item);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("list", lectureList);
        response.put("total", lectureList.size());
        response.put("page", page != null ? page : 1);
        response.put("limit", limit != null ? limit : 10);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getLectureById(@PathVariable Long id, @RequestAttribute(value = "role", required = false) String role) {
        Lecture lecture = lectureService.getLectureById(id);
        if (lecture == null) {
            return ResponseEntity.notFound().build();
        }
        
        // Only allow access to approved lectures for students
        // Admins and teachers can access all lectures
        if (!"approved".equals(lecture.getStatus())) {
            if (role == null || (!"admin".equals(role) && !"teacher".equals(role))) {
                return ResponseEntity.status(403).body(Map.of("message", "该讲义正在审核中，暂时无法访问"));
            }
        }
        
        Map<String, Object> response = new HashMap<>();
        response.put("id", lecture.getId());
        response.put("name", lecture.getTitle());
        response.put("content", lecture.getContent());
        response.put("fileUrl", lecture.getFileUrl());
        response.put("originalFilename", lecture.getOriginalFilename());
        
        // Detect file type from URL if not set
        String fileType = lecture.getType();
        if ((fileType == null || fileType.isEmpty()) && lecture.getFileUrl() != null) {
            String url = lecture.getFileUrl().toLowerCase();
            if (url.endsWith(".pdf")) {
                fileType = "pdf";
            } else if (url.endsWith(".ppt") || url.endsWith(".pptx")) {
                fileType = "ppt";
            } else if (url.endsWith(".doc") || url.endsWith(".docx")) {
                fileType = "word";
            } else if (url.endsWith(".xls") || url.endsWith(".xlsx")) {
                fileType = "excel";
            } else if (url.endsWith(".jpg") || url.endsWith(".jpeg") || 
                      url.endsWith(".png") || url.endsWith(".gif") || url.endsWith(".webp")) {
                fileType = "image";
            } else {
                fileType = "document";
            }
        }
        response.put("type", fileType != null ? fileType : "document");
        response.put("totalPages", lecture.getViewCount() != null ? Math.max(lecture.getViewCount(), 1) : 10);
        
        // Add videos field
        response.put("videos", lecture.getVideos());
        
        // Get teacher info through course
        if (lecture.getCourseId() != null) {
            Course course = courseMapper.findById(lecture.getCourseId());
            if (course != null && course.getTeacherId() != null) {
                Teacher teacher = teacherMapper.findByUserId(course.getTeacherId());
                if (teacher != null) {
                    response.put("teacherName", teacher.getName());
                    response.put("teacherAvatar", teacher.getAvatar());
                    response.put("teacherField", teacher.getField());
                }
            }
        }
        
        return ResponseEntity.ok(response);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> createLecture(@RequestBody Map<String, Object> data) {
        Lecture lecture = new Lecture();
        if (data.get("courseName") != null && !((String) data.get("courseName")).isEmpty()) {
            lecture.setCourseName((String) data.get("courseName"));
            lecture.setCourseId(1L);
        } else if (data.get("courseId") != null) {
            lecture.setCourseId(((Number) data.get("courseId")).longValue());
        }
        lecture.setTitle((String) data.get("title"));
        lecture.setContent((String) data.get("content"));
        lecture.setType((String) data.get("type"));
        lecture.setFileUrl((String) data.get("fileUrl"));
        lecture.setOriginalFilename((String) data.get("originalFilename"));
        
        // Extract PDF content if content is empty and file is PDF
        String content = (String) data.get("content");
        String fileUrl = (String) data.get("fileUrl");
        if ((content == null || content.isEmpty()) && fileUrl != null && fileUrl.toLowerCase().endsWith(".pdf")) {
            System.out.println("[createLecture] Extracting text from PDF: " + fileUrl);
            try {
                String extractedText = pdfTextExtractor.extractText(fileUrl);
                if (extractedText != null && !extractedText.isEmpty()) {
                    lecture.setContent(extractedText);
                    System.out.println("[createLecture] Extracted " + extractedText.length() + " chars from PDF");
                }
            } catch (Exception e) {
                System.out.println("[createLecture] Failed to extract PDF text: " + e.getMessage());
            }
        }
        
        // Handle videos list
        if (data.get("videos") != null) {
            try {
                String videosJson = objectMapper.writeValueAsString(data.get("videos"));
                System.out.println("[createLecture] videosJson: " + videosJson);
                lecture.setVideosJson(videosJson);
                System.out.println("[createLecture] lecture.videosJson: " + lecture.getVideosJson());
            } catch (Exception e) {
                System.out.println("[createLecture] Error parsing videos: " + e.getMessage());
                lecture.setVideosJson("[]");
            }
        }
        
        lecture.setCreatedAt(LocalDateTime.now());
        lecture.setUpdatedAt(LocalDateTime.now());
        lecture.setViewCount(0);
        lecture.setStatus("pending"); // 新上传的讲义默认为待审核状态

        try {
            lectureMapper.insert(lecture);
        } catch (Exception e) {
            System.err.println("[createLecture] Error inserting lecture: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(Map.of("message", "保存失败: " + e.getMessage()));
        }

        // Index to Elasticsearch
        try {
            Map<String, Object> doc = new HashMap<>();
            doc.put("id", lecture.getId());
            doc.put("name", lecture.getTitle());
            doc.put("title", lecture.getTitle());
            doc.put("content", lecture.getContent());
            doc.put("description", lecture.getContent());
            doc.put("type", lecture.getType());
            doc.put("courseId", lecture.getCourseId());
            doc.put("viewCount", lecture.getViewCount());
            doc.put("status", lecture.getStatus());
            doc.put("createdAt", lecture.getCreatedAt().toString());

            elasticsearchClient.index(i -> i
                .index("lectures")
                .id(String.valueOf(lecture.getId()))
                .document(doc)
            );
            elasticsearchClient.indices().refresh(r -> r.index("lectures"));
            System.out.println("[createLecture] Indexed lecture to ES: " + lecture.getId());
        } catch (Exception e) {
            System.err.println("[createLecture] Failed to index to ES: " + e.getMessage());
        }

        Map<String, Object> result = new HashMap<>();
        result.put("id", lecture.getId());
        result.put("message", "讲义创建成功");
        return ResponseEntity.ok(result);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> updateLecture(@PathVariable Long id, @RequestBody Map<String, Object> data) {
        Lecture lecture = lectureMapper.findById(id);
        if (lecture == null) {
            return ResponseEntity.notFound().build();
        }

        if (data.get("title") != null) {
            lecture.setTitle((String) data.get("title"));
        }
        if (data.get("content") != null) {
            lecture.setContent((String) data.get("content"));
        }
        if (data.get("type") != null) {
            lecture.setType((String) data.get("type"));
        }
        if (data.get("fileUrl") != null) {
            lecture.setFileUrl((String) data.get("fileUrl"));
        }
        lecture.setUpdatedAt(LocalDateTime.now());

        lectureMapper.update(lecture);

        Map<String, Object> result = new HashMap<>();
        result.put("message", "讲义更新成功");
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/videos")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> addVideos(@PathVariable Long id, @RequestBody Map<String, Object> data) {
        Lecture lecture = lectureMapper.findById(id);
        if (lecture == null) {
            return ResponseEntity.notFound().build();
        }

        List<Lecture.VideoInfo> videos = lecture.getVideos();
        if (videos == null) {
            videos = new ArrayList<>();
        }

        Lecture.VideoInfo newVideo = new Lecture.VideoInfo();
        newVideo.setVideoUrl((String) data.get("videoUrl"));
        newVideo.setVideoType((String) data.get("videoType"));
        newVideo.setOriginalFilename((String) data.get("originalVideoFilename"));
        videos.add(newVideo);

        try {
            String videosJson = objectMapper.writeValueAsString(videos);
            lectureMapper.addVideos(id, videosJson);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to save videos"));
        }

        Map<String, Object> result = new HashMap<>();
        result.put("message", "视频添加成功");
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> deleteLecture(@PathVariable Long id) {
        Lecture lecture = lectureMapper.findById(id);
        if (lecture == null) {
            return ResponseEntity.notFound().build();
        }

        System.out.println("[LectureController] Deleting lecture: " + id + ", type: " + lecture.getType());

        try {
            String bucketName = "cloud-lecture";

            // Delete videos from MinIO
            if (lecture.getVideosJson() != null && !lecture.getVideosJson().isEmpty()) {
                try {
                    List<Lecture.VideoInfo> videos = lecture.getVideos();
                    if (videos != null && !videos.isEmpty()) {
                        for (Lecture.VideoInfo video : videos) {
                            if (video.getVideoUrl() != null && !video.getVideoUrl().isEmpty()) {
                                // Try MinIO first
                                String videoKey = extractMinioKey(video.getVideoUrl());
                                if (videoKey != null && !videoKey.isEmpty()) {
                                    try {
                                        System.out.println("[LectureController] Deleting video from MinIO: " + videoKey);
                                        minioClient.removeObject(RemoveObjectArgs.builder()
                                            .bucket(bucketName)
                                            .object(videoKey)
                                            .build());
                                    } catch (Exception e) {
                                        System.out.println("[LectureController] MinIO video not found, trying local: " + e.getMessage());
                                    }
                                }
                                // Also try to delete local file
                                String localVideoPath = extractLocalFilePath(video.getVideoUrl());
                                if (localVideoPath != null) {
                                    deleteLocalFile(localVideoPath);
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    System.out.println("[LectureController] Failed to delete videos: " + e.getMessage());
                }
            }

            // Delete main file - try both MinIO and local
            if (lecture.getFileUrl() != null && !lecture.getFileUrl().isEmpty()) {
                // Try MinIO
                String fileKey = extractMinioKey(lecture.getFileUrl());
                if (fileKey != null && !fileKey.isEmpty()) {
                    try {
                        System.out.println("[LectureController] Deleting file from MinIO: " + fileKey);
                        minioClient.removeObject(RemoveObjectArgs.builder()
                            .bucket(bucketName)
                            .object(fileKey)
                            .build());
                    } catch (Exception e) {
                        System.out.println("[LectureController] MinIO file not found: " + e.getMessage());
                    }
                }
                // Also try to delete local file
                String localFilePath = extractLocalFilePath(lecture.getFileUrl());
                if (localFilePath != null) {
                    deleteLocalFile(localFilePath);
                }
            }

            lectureMapper.deleteById(id);

            // Delete from Elasticsearch
            try {
                elasticsearchClient.delete(d -> d
                    .index("lectures")
                    .id(String.valueOf(id))
                );
                elasticsearchClient.indices().refresh(r -> r.index("lectures"));
                System.out.println("[LectureController] Deleted lecture from ES: " + id);
            } catch (Exception e) {
                System.err.println("[LectureController] Failed to delete from ES: " + e.getMessage());
            }

            System.out.println("[LectureController] Lecture " + id + " deleted successfully");

            return ResponseEntity.ok().build();
        } catch (Exception e) {
            System.err.println("[LectureController] Error deleting lecture: " + e.getMessage());
            return ResponseEntity.internalServerError().body(Map.of("message", "删除失败: " + e.getMessage()));
        }
    }

    private String extractLocalFilePath(String url) {
        if (url == null || url.isEmpty()) return null;
        try {
            if (url.contains("/files/download/")) {
                String filename = url.substring(url.indexOf("/files/download/") + "/files/download/".length());
                // Handle paths like /api/files/download/lecture/filename
                if (filename.contains("/")) {
                    filename = filename.substring(filename.lastIndexOf("/") + 1);
                }
                return "uploads/" + filename;
            }
        } catch (Exception e) {
            System.out.println("[LectureController] Error extracting local file path: " + e.getMessage());
        }
        return null;
    }

    private void deleteLocalFile(String filePath) {
        try {
            java.io.File file = new java.io.File(filePath);
            if (file.exists()) {
                if (file.delete()) {
                    System.out.println("[LectureController] Deleted local file: " + filePath);
                } else {
                    System.out.println("[LectureController] Failed to delete local file: " + filePath);
                }
            } else {
                System.out.println("[LectureController] Local file not found: " + filePath);
            }
        } catch (Exception e) {
            System.out.println("[LectureController] Error deleting local file: " + e.getMessage());
        }
    }

    private String extractMinioKey(String url) {
        if (url == null || url.isEmpty()) return null;
        try {
            if (url.contains("/download/")) {
                return url.substring(url.indexOf("/download/") + "/download/".length());
            }
            if (url.contains("localhost:9000/")) {
                String afterHost = url.substring(url.indexOf("localhost:9000/") + "localhost:9000/".length());
                if (afterHost.startsWith("cloud-lecture/")) {
                    return afterHost.substring("cloud-lecture/".length());
                }
                return afterHost;
            }
            return url;
        } catch (Exception e) {
            return null;
        }
    }

    @GetMapping("/{id}/annotations")
    public ResponseEntity<?> getLectureAnnotations(@PathVariable Long id) {
        List<Annotation> annotations = annotationMapper.findByLectureId(id);
        return ResponseEntity.ok(annotations);
    }

    @PostMapping("/{id}/annotations")
    public ResponseEntity<?> saveAnnotation(@PathVariable Long id, @RequestBody Map<String, Object> data,
                                            @CurrentUser Long userId) {
        Annotation annotation = new Annotation();
        annotation.setLectureId(id);
        annotation.setUserId(userId != null ? userId : 1L);
        annotation.setPageNum(data.get("pageNum") != null ? ((Number) data.get("pageNum")).intValue() : 1);
        annotation.setContent((String) data.get("content"));
        if (data.get("positionX") != null) {
            annotation.setPositionX(((Number) data.get("positionX")).floatValue());
        }
        if (data.get("positionY") != null) {
            annotation.setPositionY(((Number) data.get("positionY")).floatValue());
        }
        annotation.setColor((String) data.get("color"));
        annotation.setCreatedAt(LocalDateTime.now());

        annotationMapper.insert(annotation);

        Map<String, Object> result = new HashMap<>();
        result.put("id", annotation.getId());
        result.put("message", "批注保存成功");
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}/video")
    public ResponseEntity<?> getLectureVideo(@PathVariable Long id) {
        Lecture lecture = lectureMapper.findById(id);
        Map<String, Object> video = new HashMap<>();
        if (lecture != null && "video".equals(lecture.getType())) {
            video.put("lectureId", id);
            video.put("videoUrl", lecture.getFileUrl());
            video.put("title", lecture.getTitle());
        } else {
            video.put("message", "该讲义不是视频类型");
        }
        return ResponseEntity.ok(video);
    }

    @DeleteMapping("/annotations/{annotationId}")
    public ResponseEntity<?> deleteAnnotation(@PathVariable Long annotationId) {
        annotationMapper.deleteById(annotationId);
        Map<String, Object> result = new HashMap<>();
        result.put("message", "批注删除成功");
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<Map<String, Object>> addComment(
            @PathVariable Long id,
            @CurrentUser Long userId,
            @RequestBody Map<String, Object> request) {
        
        Comment comment = new Comment();
        comment.setLectureId(id);
        comment.setUserId(userId);
        comment.setContent((String) request.get("content"));
        Object ratingObj = request.get("rating");
        if (ratingObj != null) {
            comment.setRating(((Number) ratingObj).intValue());
        } else {
            comment.setRating(5);
        }
        
        commentMapper.insert(comment);
        
        Map<String, Object> result = new HashMap<>();
        result.put("id", comment.getId());
        result.put("message", "评论已提交");
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}/comments")
    public ResponseEntity<List<Map<String, Object>>> getComments(@PathVariable Long id) {
        List<Comment> comments = commentMapper.findByLectureId(id);
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (Comment comment : comments) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", comment.getId());
            map.put("content", comment.getContent());
            map.put("rating", comment.getRating());
            map.put("createdAt", comment.getCreatedAt());
            result.add(map);
        }
        
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}/video-notes")
    public ResponseEntity<?> getLectureVideoNotes(@PathVariable Long id) {
        List<VideoNote> notes = videoNoteMapper.findByLectureId(id);
        return ResponseEntity.ok(notes);
    }

    @PostMapping("/{id}/video-notes")
    public ResponseEntity<?> saveVideoNote(@PathVariable Long id, @RequestBody Map<String, Object> data,
                                            @CurrentUser Long userId) {
        VideoNote note = new VideoNote();
        note.setLectureId(id);
        note.setUserId(userId != null ? userId : 1L);
        note.setTimestamp(data.get("timestamp") != null ? ((Number) data.get("timestamp")).intValue() : 0);
        note.setContent((String) data.get("content"));
        note.setCreatedAt(LocalDateTime.now());

        videoNoteMapper.insert(note);

        Map<String, Object> result = new HashMap<>();
        result.put("id", note.getId());
        result.put("message", "笔记保存成功");
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}/video-notes/{noteId}")
    public ResponseEntity<?> getVideoNote(@PathVariable Long id, @PathVariable Long noteId) {
        VideoNote note = videoNoteMapper.findById(noteId);
        if (note == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(note);
    }

    @DeleteMapping("/{id}/video-notes/{noteId}")
    public ResponseEntity<?> deleteVideoNote(@PathVariable Long id, @PathVariable Long noteId) {
        videoNoteMapper.deleteById(noteId);
        Map<String, Object> result = new HashMap<>();
        result.put("message", "视频笔记删除成功");
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<?> markLectureRead(@PathVariable Long id,
                                             @CurrentUser Long userId) {
        lectureMapper.incrementViewCount(id);
        Map<String, Object> result = new HashMap<>();
        result.put("message", "已标记为已读");
        result.put("lectureId", id);
        return ResponseEntity.ok(result);
    }

    // ==================== 讲义审核相关接口 ====================

    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getAllLecturesForAdmin(@RequestParam(required = false) String status) {
        List<Lecture> lectures;
        if (status != null && !status.isEmpty()) {
            lectures = lectureMapper.findByStatus(status);
        } else {
            lectures = lectureMapper.findAll();
        }

        List<Map<String, Object>> lectureList = new ArrayList<>();
        for (Lecture lecture : lectures) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", lecture.getId());
            item.put("title", lecture.getTitle());
            item.put("content", lecture.getContent());
            item.put("type", lecture.getType());
            item.put("fileUrl", lecture.getFileUrl());
            item.put("originalFilename", lecture.getOriginalFilename());
            item.put("status", lecture.getStatus());
            item.put("viewCount", lecture.getViewCount());
            item.put("createdAt", lecture.getCreatedAt());
            
            if (lecture.getCourseId() != null) {
                Course course = courseMapper.findById(lecture.getCourseId());
                if (course != null) {
                    item.put("courseId", course.getId());
                    item.put("courseName", course.getName());
                    if (course.getTeacherId() != null) {
                        Teacher teacher = teacherMapper.findByUserId(course.getTeacherId());
                        if (teacher != null) {
                            item.put("teacherName", teacher.getName());
                            item.put("teacherAvatar", teacher.getAvatar());
                        }
                    }
                }
            }
            lectureList.add(item);
        }

        return ResponseEntity.ok(lectureList);
    }

    @GetMapping("/pending")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getPendingLectures() {
        List<Lecture> lectures = lectureMapper.findByStatus("pending");
        
        List<Map<String, Object>> lectureList = new ArrayList<>();
        for (Lecture lecture : lectures) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", lecture.getId());
            item.put("title", lecture.getTitle());
            item.put("content", lecture.getContent());
            item.put("type", lecture.getType());
            item.put("fileUrl", lecture.getFileUrl());
            item.put("originalFilename", lecture.getOriginalFilename());
            item.put("status", lecture.getStatus());
            item.put("viewCount", lecture.getViewCount());
            item.put("createdAt", lecture.getCreatedAt());
            
            if (lecture.getCourseId() != null) {
                Course course = courseMapper.findById(lecture.getCourseId());
                if (course != null) {
                    item.put("courseId", course.getId());
                    item.put("courseName", course.getName());
                    if (course.getTeacherId() != null) {
                        Teacher teacher = teacherMapper.findByUserId(course.getTeacherId());
                        if (teacher != null) {
                            item.put("teacherName", teacher.getName());
                            item.put("teacherAvatar", teacher.getAvatar());
                        }
                    }
                }
            }
            lectureList.add(item);
        }

        return ResponseEntity.ok(lectureList);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> approveLecture(@PathVariable Long id, @CurrentUser Long userId) {
        Lecture lecture = lectureMapper.findById(id);
        if (lecture == null) {
            return ResponseEntity.notFound().build();
        }

        lecture.setStatus("approved");
        lecture.setApprovedBy(userId);
        lecture.setApprovedAt(LocalDateTime.now());
        lectureMapper.approve(id, userId);

        // Index to Elasticsearch
        try {
            Map<String, Object> doc = new HashMap<>();
            doc.put("id", lecture.getId());
            doc.put("name", lecture.getTitle());
            doc.put("title", lecture.getTitle());
            doc.put("content", lecture.getContent());
            doc.put("description", lecture.getContent());
            doc.put("type", lecture.getType());
            doc.put("courseId", lecture.getCourseId());
            doc.put("viewCount", lecture.getViewCount());
            doc.put("status", "approved");
            doc.put("createdAt", lecture.getCreatedAt().toString());

            elasticsearchClient.index(i -> i
                .index("lectures")
                .id(String.valueOf(lecture.getId()))
                .document(doc)
            );
            elasticsearchClient.indices().refresh(r -> r.index("lectures"));
        } catch (Exception e) {
            System.err.println("[approveLecture] Failed to index to ES: " + e.getMessage());
        }

        // Send notification to teacher
        try {
            if (lecture.getCourseId() != null) {
                Course course = courseMapper.findById(lecture.getCourseId());
                if (course != null && course.getTeacherId() != null) {
                    Teacher teacher = teacherMapper.findById(course.getTeacherId());
                    if (teacher != null) {
                        String dataJson = "{\"lectureId\": " + lecture.getId() + ", \"status\": \"approved\"}";
                        messageService.createMessage(teacher.getUserId(), "讲义审核通过", 
                            "您的讲义《" + lecture.getTitle() + "》已通过审核，现已对学生可见。", "system", dataJson);
                        System.out.println("[approveLecture] Notification sent to teacher: " + teacher.getUserId());
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[approveLecture] Failed to send notification: " + e.getMessage());
        }

        Map<String, Object> result = new HashMap<>();
        result.put("message", "讲义审核通过");
        result.put("id", lecture.getId());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> rejectLecture(@PathVariable Long id, @RequestBody Map<String, Object> data) {
        Lecture lecture = lectureMapper.findById(id);
        if (lecture == null) {
            return ResponseEntity.notFound().build();
        }

        lecture.setStatus("rejected");
        String reason = (String) data.get("reason");
        lectureMapper.reject(id, reason);

        // Remove from Elasticsearch if exists
        try {
            elasticsearchClient.delete(d -> d
                .index("lectures")
                .id(String.valueOf(id))
            );
        } catch (Exception e) {
            System.err.println("[rejectLecture] Failed to delete from ES: " + e.getMessage());
        }

        // Send notification to teacher
        try {
            if (lecture.getCourseId() != null) {
                Course course = courseMapper.findById(lecture.getCourseId());
                if (course != null && course.getTeacherId() != null) {
                    Teacher teacher = teacherMapper.findById(course.getTeacherId());
                    if (teacher != null) {
                        String content = "您的讲义《" + lecture.getTitle() + "》未通过审核。";
                        if (reason != null && !reason.isEmpty()) {
                            content += "原因：" + reason;
                        }
                        String dataJson = "{\"lectureId\": " + lecture.getId() + ", \"status\": \"rejected\", \"reason\": \"" + (reason != null ? reason : "") + "\"}";
                        messageService.createMessage(teacher.getUserId(), "讲义审核未通过", content, "system", dataJson);
                        System.out.println("[rejectLecture] Notification sent to teacher: " + teacher.getUserId());
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[rejectLecture] Failed to send notification: " + e.getMessage());
        }

        Map<String, Object> result = new HashMap<>();
        result.put("message", "讲义已拒绝");
        result.put("id", lecture.getId());
        result.put("reason", data.get("reason"));
        return ResponseEntity.ok(result);
    }
}
