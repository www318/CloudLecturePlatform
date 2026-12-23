package com.cloudlecture.platform.service;

import com.cloudlecture.platform.dto.SubmissionRequest;
import com.cloudlecture.platform.entity.Course;
import com.cloudlecture.platform.entity.Enrollment;
import com.cloudlecture.platform.entity.Submission;
import com.cloudlecture.platform.mapper.CourseMapper;
import com.cloudlecture.platform.mapper.EnrollmentMapper;
import com.cloudlecture.platform.mapper.SubmissionMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class StudentService {

    private final EnrollmentMapper enrollmentMapper;
    private final CourseMapper courseMapper;
    private final SubmissionMapper submissionMapper;
    private final HomeworkService homeworkService;

    public StudentService(EnrollmentMapper enrollmentMapper, CourseMapper courseMapper, 
                          SubmissionMapper submissionMapper, HomeworkService homeworkService) {
        this.enrollmentMapper = enrollmentMapper;
        this.courseMapper = courseMapper;
        this.submissionMapper = submissionMapper;
        this.homeworkService = homeworkService;
    }

    public List<Course> getMyCourses(Long studentId) {
        List<Enrollment> enrollments = enrollmentMapper.findByStudentId(studentId);
        return enrollments.stream()
                .map(e -> courseMapper.findById(e.getCourseId()))
                .collect(Collectors.toList());
    }

    public List<Submission> getMyHomeworks(Long studentId) {
        return submissionMapper.findByStudentId(studentId);
    }

    public Submission submitHomework(Long homeworkId, Long studentId, SubmissionRequest request) {
        return homeworkService.submitHomework(
            homeworkId,
            studentId,
            request.getContent(),
            request.getFileUrl(),
            request.getImageUrls(),
            request.getAttachmentUrls(),
            request.getOriginalAttachmentNames()
        );
    }

    public List<com.cloudlecture.platform.entity.Grade> getMyGrades(Long studentId) {
        return null;
    }

    public Object getProgress(Long studentId) {
        List<Enrollment> enrollments = enrollmentMapper.findByStudentId(studentId);
        int totalCourses = enrollments.size();
        long completedCourses = enrollments.stream()
                .filter(e -> "COMPLETED".equals(e.getStatus()))
                .count();
        return new Progress(totalCourses, completedCourses);
    }

    public static class Progress {
        private final int totalCourses;
        private final long completedCourses;

        public Progress(int totalCourses, long completedCourses) {
            this.totalCourses = totalCourses;
            this.completedCourses = completedCourses;
        }

        public int getTotalCourses() {
            return totalCourses;
        }

        public long getCompletedCourses() {
            return completedCourses;
        }
    }
}
