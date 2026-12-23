package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.*;
import com.cloudlecture.platform.mapper.*;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class AdminService {

    private final UserMapper userMapper;
    private final CourseMapper courseMapper;
    private final SubmissionMapper submissionMapper;
    private final EnrollmentMapper enrollmentMapper;

    public AdminService(UserMapper userMapper, CourseMapper courseMapper,
                       SubmissionMapper submissionMapper, EnrollmentMapper enrollmentMapper) {
        this.userMapper = userMapper;
        this.courseMapper = courseMapper;
        this.submissionMapper = submissionMapper;
        this.enrollmentMapper = enrollmentMapper;
    }

    public List<User> getAllUsers() {
        return userMapper.findAll();
    }

    public List<Course> getAllCourses() {
        return courseMapper.findAll();
    }

    public Map<String, Object> getSystemStats() {
        int userCount = userMapper.findAll().size();
        int courseCount = courseMapper.findAll().size();
        int studentCount = userMapper.findByRole("STUDENT").size();
        int teacherCount = userMapper.findByRole("TEACHER").size();
        int submissionCount = submissionMapper.findAll().size();
        int enrollmentCount = 0;
        for (var course : courseMapper.findAll()) {
            enrollmentCount += enrollmentMapper.countByCourseId(course.getId());
        }
        
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", userCount);
        stats.put("totalCourses", courseCount);
        stats.put("totalStudents", studentCount);
        stats.put("totalTeachers", teacherCount);
        stats.put("totalSubmissions", submissionCount);
        stats.put("totalEnrollments", enrollmentCount);
        return stats;
    }

    public void deleteUser(Long id) {
        userMapper.findById(id);
        userMapper.deleteById(id);
    }
}
