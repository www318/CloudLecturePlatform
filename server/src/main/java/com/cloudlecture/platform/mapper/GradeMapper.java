package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Grade;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface GradeMapper {

    int insert(Grade grade);

    int update(Grade grade);

    int deleteById(Long id);

    Grade findById(Long id);

    Grade findBySubmissionId(Long submissionId);

    List<Grade> findByCourseId(Long courseId);

    List<Grade> findByStudentId(Long studentId);

    List<Grade> findAll();
}
