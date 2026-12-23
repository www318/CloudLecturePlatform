package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.Lecture;
import com.cloudlecture.platform.entity.User;
import com.cloudlecture.platform.mapper.*;
import com.cloudlecture.platform.service.CourseService;
import com.cloudlecture.platform.service.LectureService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/student/lectures")
public class StudentLectureController {

    private final LectureService lectureService;
    private final CourseService courseService;
    private final EnrollmentMapper enrollmentMapper;
    private final LectureMapper lectureMapper;
    private final HistoryMapper historyMapper;

    public StudentLectureController(LectureService lectureService, CourseService courseService,
                                     EnrollmentMapper enrollmentMapper, LectureMapper lectureMapper,
                                     HistoryMapper historyMapper) {
        this.lectureService = lectureService;
        this.courseService = courseService;
        this.enrollmentMapper = enrollmentMapper;
        this.lectureMapper = lectureMapper;
        this.historyMapper = historyMapper;
    }

    @GetMapping
    public ResponseEntity<?> getMyLectures(@AuthenticationPrincipal Long userId) {
        if (userId == null) {
            return ResponseEntity.ok(new ArrayList<>());
        }

        List<Lecture> allLectures = lectureService.getAllLectures();
        
        Map<String, Object> response = new HashMap<>();
        response.put("list", allLectures);
        response.put("total", allLectures.size());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{lectureId}/progress")
    public ResponseEntity<?> getLectureProgress(@PathVariable Long lectureId, @AuthenticationPrincipal Long userId) {
        Lecture lecture = lectureMapper.findById(lectureId);
        if (lecture == null) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> progress = new HashMap<>();
        progress.put("lectureId", lectureId);
        progress.put("title", lecture.getTitle());
        progress.put("viewCount", lecture.getViewCount());
        progress.put("hasRead", false);
        progress.put("lastReadAt", null);
        progress.put("annotationsCount", 0);
        progress.put("notesCount", 0);

        return ResponseEntity.ok(progress);
    }

    @PostMapping("/{lectureId}/read")
    public ResponseEntity<?> markLectureRead(@PathVariable Long lectureId, @AuthenticationPrincipal Long userId) {
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
        }

        Lecture lecture = lectureMapper.findById(lectureId);
        if (lecture == null) {
            return ResponseEntity.notFound().build();
        }

        lectureService.incrementViewCount(lectureId);

        Map<String, Object> result = new HashMap<>();
        result.put("message", "阅读记录已更新");
        result.put("lectureId", lectureId);
        result.put("readAt", LocalDateTime.now().toString());

        return ResponseEntity.ok(result);
    }
}
