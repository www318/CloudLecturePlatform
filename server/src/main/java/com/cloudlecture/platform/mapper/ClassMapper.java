package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Clazz;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface ClassMapper {
    Clazz findById(@Param("id") Long id);
    List<Clazz> findAll();
    List<Clazz> findByTeacherId(@Param("teacherId") Long teacherId);
    int insert(Clazz clazz);
    int update(Clazz clazz);
    int deleteById(@Param("id") Long id);
}
