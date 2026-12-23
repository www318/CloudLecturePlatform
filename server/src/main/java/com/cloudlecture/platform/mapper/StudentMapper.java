package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Student;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StudentMapper {

    Student findByUserId(@Param("userId") Long userId);

    Student findById(@Param("id") Long id);

    Student findByUsername(@Param("username") String username);

    List<Student> findAll();

    int insert(Student student);

    int update(Student student);
}
