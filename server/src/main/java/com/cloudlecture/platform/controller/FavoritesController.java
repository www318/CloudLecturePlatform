package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.Course;
import com.cloudlecture.platform.entity.Lecture;
import com.cloudlecture.platform.entity.Teacher;
import com.cloudlecture.platform.mapper.CourseMapper;
import com.cloudlecture.platform.mapper.LectureMapper;
import com.cloudlecture.platform.mapper.TeacherMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/favorites")
public class FavoritesController {

    private final Map<Long, List<Map<String, Object>>> userFavorites = new HashMap<>();
    private Long nextId = 1L;

    @Autowired
    private LectureMapper lectureMapper;

    @Autowired
    private CourseMapper courseMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    private Long getUserId(jakarta.servlet.http.HttpServletRequest request) {
        Object userId = request.getAttribute("userId");
        if (userId instanceof Long) {
            return (Long) userId;
        }
        return 1L;
    }

    @GetMapping
    public ResponseEntity<?> getFavorites(jakarta.servlet.http.HttpServletRequest request) {
        Long userId = getUserId(request);
        System.out.println("[FavoritesController] getFavorites called, userId: " + userId);

        if (!userFavorites.containsKey(userId)) {
            List<Map<String, Object>> defaultFolders = new ArrayList<>();
            Map<String, Object> defaultFolder = new HashMap<>();
            defaultFolder.put("id", "1");
            defaultFolder.put("name", "默认收藏夹");
            defaultFolder.put("items", new ArrayList<>());
            defaultFolders.add(defaultFolder);
            return ResponseEntity.ok(Map.of(
                "code", 200,
                "message", "success",
                "data", defaultFolders
            ));
        }

        return ResponseEntity.ok(Map.of(
            "code", 200,
            "message", "success",
            "data", userFavorites.get(userId)
        ));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createFavorite(jakarta.servlet.http.HttpServletRequest request,
                                               @RequestBody Map<String, Object> body) {
        Long userId = getUserId(request);
        String name = (String) body.get("name");
        String description = (String) body.get("description");

        Map<String, Object> folder = new HashMap<>();
        folder.put("id", nextId++);
        folder.put("name", name);
        folder.put("description", description);
        folder.put("items", new ArrayList<>());
        folder.put("createdAt", new Date().toString());

        userFavorites.computeIfAbsent(userId, k -> new ArrayList<>()).add(folder);

        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "success");
        response.put("data", folder);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{folderId}")
    public ResponseEntity<Map<String, Object>> deleteFavorite(jakarta.servlet.http.HttpServletRequest request,
                                                 @PathVariable Long folderId) {
        Long userId = getUserId(request);
        List<Map<String, Object>> folders = userFavorites.get(userId);
        if (folders != null) {
            folders.removeIf(f -> f.get("id").equals(folderId));
        }

        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "删除成功");
        response.put("data", null);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/lectures/{lectureId}")
    public ResponseEntity<Map<String, Object>> collectLecture(jakarta.servlet.http.HttpServletRequest request,
                                               @PathVariable Long lectureId,
                                               @RequestBody(required = false) Map<String, Object> body) {
        Long userId = getUserId(request);
        Long folderId = body != null && body.get("folderId") != null
            ? Long.parseLong(body.get("folderId").toString())
            : 1L;

        Lecture lecture = lectureMapper.findById(lectureId);

        List<Map<String, Object>> folders = userFavorites.computeIfAbsent(userId, k -> {
            List<Map<String, Object>> defaultFolders = new ArrayList<>();
            Map<String, Object> defaultFolder = new HashMap<>();
            defaultFolder.put("id", 1L);
            defaultFolder.put("name", "默认收藏夹");
            defaultFolder.put("description", "默认收藏夹");
            defaultFolder.put("items", new ArrayList<>());
            defaultFolder.put("createdAt", new Date().toString());
            defaultFolders.add(defaultFolder);
            return defaultFolders;
        });

        boolean found = false;
        for (Map<String, Object> folder : folders) {
            if (folder.get("id").equals(folderId)) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> items = (List<Map<String, Object>>) folder.get("items");
                boolean alreadyExists = items.stream().anyMatch(i -> i.get("id").equals(lectureId));
                if (!alreadyExists) {
                    Map<String, Object> item = new HashMap<>();
                    item.put("id", lectureId);
                    item.put("title", lecture != null ? lecture.getTitle() : "讲义-" + lectureId);
                    item.put("teacher", lecture != null && lecture.getCourseName() != null ? lecture.getCourseName() : "教师-" + lectureId);
                    item.put("time", new Date().toString());
                    item.put("type", lecture != null ? lecture.getType() : "pdf");
                    if (lecture != null && lecture.getVideos() != null && !lecture.getVideos().isEmpty()) {
                        item.put("hasVideo", true);
                    } else {
                        item.put("hasVideo", false);
                    }

                    if (lecture != null && lecture.getCourseId() != null) {
                        Course course = courseMapper.findById(lecture.getCourseId());
                        if (course != null && course.getTeacherId() != null) {
                            Teacher teacher = teacherMapper.findById(course.getTeacherId());
                            if (teacher != null) {
                                item.put("teacherName", teacher.getName());
                                item.put("teacherAvatar", teacher.getAvatar());
                            }
                        }
                    }

                    items.add(item);
                }
                found = true;
                break;
            }
        }

        if (!found && folders.size() > 0) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = (List<Map<String, Object>>) folders.get(0).get("items");
            boolean alreadyExists = items.stream().anyMatch(i -> i.get("id").equals(lectureId));
            if (!alreadyExists) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", lectureId);
                item.put("title", lecture != null ? lecture.getTitle() : "讲义-" + lectureId);
                item.put("teacher", lecture != null && lecture.getCourseName() != null ? lecture.getCourseName() : "教师-" + lectureId);
                item.put("time", new Date().toString());
                item.put("type", lecture != null ? lecture.getType() : "pdf");
                if (lecture != null && lecture.getVideos() != null && !lecture.getVideos().isEmpty()) {
                    item.put("hasVideo", true);
                } else {
                    item.put("hasVideo", false);
                }

                if (lecture != null && lecture.getCourseId() != null) {
                    Course course = courseMapper.findById(lecture.getCourseId());
                    if (course != null && course.getTeacherId() != null) {
                        Teacher teacher = teacherMapper.findById(course.getTeacherId());
                        if (teacher != null) {
                            item.put("teacherName", teacher.getName());
                            item.put("teacherAvatar", teacher.getAvatar());
                        }
                    }
                }

                items.add(item);
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "收藏成功");
        response.put("data", null);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/lectures/{lectureId}")
    public ResponseEntity<Map<String, Object>> uncollectLecture(jakarta.servlet.http.HttpServletRequest request,
                                                  @PathVariable Long lectureId) {
        Long userId = getUserId(request);
        List<Map<String, Object>> folders = userFavorites.get(userId);
        if (folders != null) {
            for (Map<String, Object> folder : folders) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> items = (List<Map<String, Object>>) folder.get("items");
                items.removeIf(i -> i.get("id").equals(lectureId));
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "已移除收藏");
        response.put("data", null);
        return ResponseEntity.ok(response);
    }
}
