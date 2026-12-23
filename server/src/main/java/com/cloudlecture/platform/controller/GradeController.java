package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.dto.Result;
import com.cloudlecture.platform.entity.Grade;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.GradeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/grades")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class GradeController {

    @Autowired
    private GradeService gradeService;

    @PostMapping("/submissions/{submissionId}")
    @RequiresRole({"admin", "teacher"})
    public Result<Grade> gradeSubmission(
            @PathVariable Long submissionId,
            @RequestAttribute("userId") Long userId,
            @RequestBody Map<String, Object> request) {
        try {
            Object scoreObj = request.get("score");
            if (scoreObj == null) {
                return Result.error("分数不能为空");
            }
            BigDecimal score = new BigDecimal(scoreObj.toString());
            String comment = (String) request.get("comment");
            Grade grade = gradeService.gradeSubmission(submissionId, score, comment, userId);
            return Result.success(grade);
        } catch (NumberFormatException e) {
            return Result.error("分数格式不正确");
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}")
    @RequiresRole({"admin", "teacher"})
    public Result<Grade> updateGrade(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        BigDecimal score = request.containsKey("score")
                ? new BigDecimal(request.get("score").toString()) : null;
        String comment = (String) request.get("comment");
        Grade grade = gradeService.updateGrade(id, score, comment);
        return Result.success(grade);
    }

    @GetMapping("/courses/{courseId}")
    @RequiresRole({"admin", "teacher"})
    public Result<List<Grade>> getCourseGrades(@PathVariable Long courseId) {
        List<Grade> grades = gradeService.getCourseGrades(courseId);
        return Result.success(grades);
    }

    @GetMapping("/courses/{courseId}/stats")
    @RequiresRole({"admin", "teacher"})
    public Result<Map<String, Object>> getCourseGradeStats(@PathVariable Long courseId) {
        Map<String, Object> stats = gradeService.getCourseGradeStats(courseId);
        return Result.success(stats);
    }

    @GetMapping("/my")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<List<Grade>> getMyGrades(@RequestAttribute("userId") Long userId) {
        List<Grade> grades = gradeService.getStudentGrades(userId);
        return Result.success(grades);
    }

    @GetMapping("/my/stats")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Map<String, Object>> getMyGradeStats(@RequestAttribute("userId") Long userId) {
        Map<String, Object> stats = gradeService.getStudentGradeStats(userId);
        return Result.success(stats);
    }

    @DeleteMapping("/{id}")
    @RequiresRole({"admin", "teacher"})
    public Result<Void> deleteGrade(@PathVariable Long id) {
        gradeService.deleteGrade(id);
        return Result.success();
    }
}
