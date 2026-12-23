package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Teacher;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TeacherMapper {

    Teacher findByUserId(@Param("userId") Long userId);

    Teacher findById(@Param("id") Long id);

    List<Teacher> findAll();

    int insert(Teacher teacher);

    int update(Teacher teacher);
}
