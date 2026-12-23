package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Homework;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface HomeworkMapper {

    int insert(Homework homework);

    int update(Homework homework);

    int deleteById(Long id);

    Homework findById(Long id);

    List<Homework> findAll();

    List<Homework> findByCourseId(Long courseId);

    List<Homework> findByCourseIdWithCourseInfo(Long courseId);

    List<Homework> findAllWithCourseInfo();

    int countByCourseId(Long courseId);
}
