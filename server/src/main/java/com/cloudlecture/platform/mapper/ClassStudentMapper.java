package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.ClassStudent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ClassStudentMapper {
    
    ClassStudent findById(@Param("id") Long id);
    
    List<ClassStudent> findByClassId(@Param("classId") Long classId);
    
    List<ClassStudent> findByStudentId(@Param("studentId") Long studentId);
    
    ClassStudent findByClassIdAndStudentId(@Param("classId") Long classId, @Param("studentId") Long studentId);
    
    int insert(ClassStudent classStudent);
    
    int update(ClassStudent classStudent);
    
    int deleteById(@Param("id") Long id);
    
    int deleteByClassIdAndStudentId(@Param("classId") Long classId, @Param("studentId") Long studentId);
    
    int countByClassId(@Param("classId") Long classId);
    
    int countByStudentId(@Param("studentId") Long studentId);
}
