package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Enrollment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface EnrollmentMapper {

    int insert(Enrollment enrollment);

    int update(Enrollment enrollment);

    int deleteById(Long id);

    Enrollment findById(Long id);

    List<Enrollment> findByStudentId(Long studentId);

    List<Enrollment> findByCourseId(Long courseId);

    Enrollment findByCourseIdAndStudentId(@Param("courseId") Long courseId, @Param("studentId") Long studentId);

    int countByCourseId(Long courseId);

    int countByStudentId(Long studentId);

    boolean existsByCourseIdAndStudentId(@Param("courseId") Long courseId, @Param("studentId") Long studentId);
}
