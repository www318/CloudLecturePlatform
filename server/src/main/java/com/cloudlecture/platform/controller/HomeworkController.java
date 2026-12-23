package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.dto.Result;
import com.cloudlecture.platform.entity.Homework;
import com.cloudlecture.platform.entity.Submission;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.HomeworkService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/homework")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class HomeworkController {

    @Autowired
    private HomeworkService homeworkService;

    @GetMapping
    public Result<List<Homework>> getAllHomework() {
        return Result.success(homeworkService.getAllHomework());
    }

    @GetMapping("/{id}")
    public Result<Homework> getHomeworkById(@PathVariable Long id) {
        Homework homework = homeworkService.getHomeworkById(id);
        if (homework == null) {
            return Result.error("作业不存在");
        }
        return Result.success(homework);
    }

    @GetMapping("/course/{courseId}")
    public Result<List<Homework>> getCourseHomework(@PathVariable Long courseId) {
        List<Homework> homework = homeworkService.getCourseHomework(courseId);
        return Result.success(homework);
    }

    @PostMapping("/{id}/submit")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Submission> submitHomework(
            @PathVariable Long id,
            @RequestAttribute("userId") Long userId,
            @RequestBody Map<String, String> request) {
        String content = request.get("content");
        String fileUrl = request.get("fileUrl");
        String imageUrls = request.get("imageUrls");
        String attachmentUrls = request.get("attachmentUrls");
        String originalAttachmentNames = request.get("originalAttachmentNames");

        Submission submission = homeworkService.submitHomework(id, userId, content, fileUrl, imageUrls, attachmentUrls, originalAttachmentNames);
        return Result.success(submission);
    }

    @GetMapping("/{id}/submissions")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> getHomeworkSubmissions(@PathVariable Long id) {
        List<Submission> submissions = homeworkService.getHomeworkSubmissions(id);
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("submissions", submissions);
        result.put("total", submissions.size());
        return result;
    }

    @PostMapping
    @RequiresRole({"admin", "teacher"})
    public Result<Homework> createHomework(@RequestBody Homework homework) {
        Homework created = homeworkService.createHomework(homework);
        return Result.success(created);
    }

    @PutMapping("/{id}")
    @RequiresRole({"admin", "teacher"})
    public Result<Homework> updateHomework(@PathVariable Long id, @RequestBody Homework homework) {
        Homework updated = homeworkService.updateHomework(id, homework);
        return Result.success(updated);
    }

    @DeleteMapping("/{id}")
    @RequiresRole({"admin", "teacher"})
    public Result<Void> deleteHomework(@PathVariable Long id) {
        homeworkService.deleteHomework(id);
        return Result.success();
    }
}
