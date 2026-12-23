package com.cloudlecture.platform.service;

import com.cloudlecture.platform.exception.BusinessException;
import com.cloudlecture.platform.dto.CourseRequest;
import com.cloudlecture.platform.dto.HomeworkRequest;
import com.cloudlecture.platform.entity.Course;
import com.cloudlecture.platform.mapper.CourseMapper;
import com.cloudlecture.platform.mapper.EnrollmentMapper;
import com.cloudlecture.platform.mapper.GradeMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TeacherService {

    private final CourseMapper courseMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final HomeworkService homeworkService;
    private final GradeService gradeService;

    public TeacherService(CourseMapper courseMapper, EnrollmentMapper enrollmentMapper,
                          HomeworkService homeworkService, GradeService gradeService) {
        this.courseMapper = courseMapper;
        this.enrollmentMapper = enrollmentMapper;
        this.homeworkService = homeworkService;
        this.gradeService = gradeService;
    }

    public List<Course> getMyCourses(Long teacherId) {
        return courseMapper.findByTeacherId(teacherId);
    }

    public List<com.cloudlecture.platform.entity.Enrollment> getMyStudents(Long teacherId) {
        List<Course> courses = courseMapper.findByTeacherId(teacherId);
        return courses.stream()
                .flatMap(c -> enrollmentMapper.findByCourseId(c.getId()).stream())
                .collect(java.util.stream.Collectors.toList());
    }

    public Course createCourse(CourseRequest request, Long teacherId) {
        return null;
    }

    public com.cloudlecture.platform.entity.Homework assignHomework(Long courseId, HomeworkRequest request) {
        Course course = courseMapper.findById(courseId);
        if (course == null) {
            throw new BusinessException(404, "课程不存在");
        }
        com.cloudlecture.platform.entity.Homework homework = new com.cloudlecture.platform.entity.Homework();
        homework.setCourseId(courseId);
        homework.setTitle(request.getTitle());
        homework.setDescription(request.getDescription());
        homework.setDeadline(request.getDeadline());
        return homeworkService.createHomework(homework);
    }

    public List<com.cloudlecture.platform.entity.Submission> getSubmissions(Long homeworkId) {
        return homeworkService.getHomeworkSubmissions(homeworkId);
    }

    public List<com.cloudlecture.platform.entity.Grade> getCourseGrades(Long courseId) {
        return gradeService.getCourseGrades(courseId);
    }
}
