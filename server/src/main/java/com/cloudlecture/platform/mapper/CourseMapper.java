package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Course;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CourseMapper {

    int insert(Course course);

    int update(Course course);

    int deleteById(Long id);

    Course findById(Long id);

    List<Course> findAll();

    List<Course> findByTeacherId(Long teacherId);

    List<Course> findPublishedCourses();

    int countStudentsByCourseId(Long courseId);
}
