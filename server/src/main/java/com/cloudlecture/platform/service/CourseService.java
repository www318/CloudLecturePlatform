package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.Course;
import com.cloudlecture.platform.entity.Enrollment;
import com.cloudlecture.platform.mapper.CourseMapper;
import com.cloudlecture.platform.mapper.EnrollmentMapper;
import com.cloudlecture.platform.mapper.StudentMapper;
import com.cloudlecture.platform.mapper.TeacherMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CourseService {

    @Autowired
    private CourseMapper courseMapper;

    @Autowired
    private EnrollmentMapper enrollmentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private StudentMapper studentMapper;

    // ============ 课程管理 ============

    public Course createCourse(Course course) {
        courseMapper.insert(course);
        return course;
    }

    public Course getCourseById(Long id) {
        return courseMapper.findById(id);
    }

    public List<Course> getAllCourses() {
        return courseMapper.findAll();
    }

    public List<Course> getPublishedCourses() {
        return courseMapper.findPublishedCourses();
    }

    public List<Course> getTeacherCourses(Long teacherUserId) {
        // 通过 user_id 找到 teacher_id
        com.cloudlecture.platform.entity.Teacher teacher = teacherMapper.findByUserId(teacherUserId);
        if (teacher == null) {
            return List.of();
        }
        return courseMapper.findByTeacherId(teacher.getId());
    }

    public Course updateCourse(Long id, Course course) {
        course.setId(id);
        courseMapper.update(course);
        return courseMapper.findById(id);
    }

    @Transactional
    public Course updateCourseWithAuth(Long id, Course course, Long teacherUserId) {
        // 获取课程信息
        Course existingCourse = courseMapper.findById(id);
        if (existingCourse == null) {
            throw new RuntimeException("课程不存在");
        }

        // 验证权限：教师只能修改自己创建的课程
        com.cloudlecture.platform.entity.Teacher teacher = teacherMapper.findByUserId(teacherUserId);
        if (teacher == null) {
            throw new RuntimeException("教师不存在");
        }

        if (!existingCourse.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限修改课程：您不是该课程的授课教师");
        }

        course.setId(id);
        courseMapper.update(course);
        return courseMapper.findById(id);
    }

    public void deleteCourse(Long id) {
        courseMapper.deleteById(id);
    }

    @Transactional
    public void deleteCourseWithAuth(Long id, Long teacherUserId) {
        // 获取课程信息
        Course existingCourse = courseMapper.findById(id);
        if (existingCourse == null) {
            throw new RuntimeException("课程不存在");
        }

        // 验证权限：教师只能删除自己创建的课程
        com.cloudlecture.platform.entity.Teacher teacher = teacherMapper.findByUserId(teacherUserId);
        if (teacher == null) {
            throw new RuntimeException("教师不存在");
        }

        if (!existingCourse.getTeacherId().equals(teacher.getId())) {
            throw new RuntimeException("没有权限删除课程：您不是该课程的授课教师");
        }

        courseMapper.deleteById(id);
    }

    // ============ 选课管理 ============

    @Transactional
    public Enrollment enrollCourse(Long courseUserId, Long studentUserId) {
        // 获取 student_id
        com.cloudlecture.platform.entity.Student student = studentMapper.findByUserId(studentUserId);
        if (student == null) {
            throw new RuntimeException("学生不存在");
        }

        // 检查是否已选课
        Course course = courseMapper.findById(courseUserId);
        if (course == null) {
            throw new RuntimeException("课程不存在");
        }

        boolean alreadyEnrolled = enrollmentMapper.existsByCourseIdAndStudentId(course.getId(), student.getId());
        if (alreadyEnrolled) {
            throw new RuntimeException("已经选过该课程");
        }

        // 检查选课人数限制
        if (course.getMaxStudents() != null && course.getMaxStudents() > 0) {
            int currentCount = enrollmentMapper.countByCourseId(course.getId());
            if (currentCount >= course.getMaxStudents()) {
                throw new RuntimeException("课程已满员");
            }
        }

        Enrollment enrollment = new Enrollment(course.getId(), student.getId());
        enrollmentMapper.insert(enrollment);
        return enrollment;
    }

    @Transactional
    public void dropCourse(Long courseUserId, Long studentUserId) {
        com.cloudlecture.platform.entity.Student student = studentMapper.findByUserId(studentUserId);
        if (student == null) {
            throw new RuntimeException("学生不存在");
        }

        Course course = courseMapper.findById(courseUserId);
        if (course == null) {
            throw new RuntimeException("课程不存在");
        }

        Enrollment enrollment = enrollmentMapper.findByCourseIdAndStudentId(course.getId(), student.getId());
        if (enrollment == null) {
            throw new RuntimeException("未选该课程");
        }

        enrollment.setStatus("dropped");
        enrollmentMapper.update(enrollment);
    }

    public List<Enrollment> getStudentEnrollments(Long studentUserId) {
        com.cloudlecture.platform.entity.Student student = studentMapper.findByUserId(studentUserId);
        if (student == null) {
            return List.of();
        }
        List<Enrollment> enrollments = enrollmentMapper.findByStudentId(student.getId());
        // Filter to only include published courses
        return enrollments.stream()
            .filter(e -> {
                Course course = courseMapper.findById(e.getCourseId());
                return course != null && "published".equals(course.getStatus());
            })
            .toList();
    }

    public List<Enrollment> getCourseEnrollments(Long courseId) {
        return enrollmentMapper.findByCourseId(courseId);
    }

    public Map<String, Object> getCourseStats(Long courseId) {
        Course course = courseMapper.findById(courseId);
        if (course == null) {
            throw new RuntimeException("课程不存在");
        }

        int studentCount = enrollmentMapper.countByCourseId(courseId);

        Map<String, Object> stats = new HashMap<>();
        stats.put("courseId", courseId);
        stats.put("courseName", course.getName());
        stats.put("teacherId", course.getTeacherId());
        stats.put("studentCount", studentCount);
        stats.put("maxStudents", course.getMaxStudents());

        return stats;
    }

    public boolean isTeacherOfCourse(Long teacherUserId, Long courseId) {
        com.cloudlecture.platform.entity.Teacher teacher = teacherMapper.findByUserId(teacherUserId);
        if (teacher == null) {
            return false;
        }
        Course course = courseMapper.findById(courseId);
        if (course == null) {
            return false;
        }
        return course.getTeacherId() != null && course.getTeacherId().equals(teacher.getId());
    }
}
