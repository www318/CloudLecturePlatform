package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Annotation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface AnnotationMapper {
    Annotation findById(@Param("id") Long id);
    List<Annotation> findByLectureId(@Param("lectureId") Long lectureId);
    List<Annotation> findByLectureAndUser(@Param("lectureId") Long lectureId, @Param("userId") Long userId);
    int insert(Annotation annotation);
    int update(Annotation annotation);
    int deleteById(@Param("id") Long id);
}
