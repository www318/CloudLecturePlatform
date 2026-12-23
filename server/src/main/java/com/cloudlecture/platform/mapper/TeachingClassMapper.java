package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Class;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface TeachingClassMapper {
    Class findById(@Param("id") Long id);
    List<Class> findAll();
    List<Class> findByTeacherId(@Param("teacherId") Long teacherId);
    List<Class> findByCourseId(@Param("courseId") Long courseId);
    int insert(Class clazz);
    int update(Class clazz);
    int deleteById(@Param("id") Long id);
}
