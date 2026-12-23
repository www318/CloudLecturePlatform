package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.CourseRating;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface CourseRatingMapper {
    List<CourseRating> findByCourseId(@Param("courseId") Long courseId);
    List<CourseRating> findByUserId(@Param("userId") Long userId);
    CourseRating findByCourseIdAndUserId(@Param("courseId") Long courseId, @Param("userId") Long userId);
    Double findAverageRating(@Param("courseId") Long courseId);
    int insert(CourseRating rating);
    int update(CourseRating rating);
    int deleteById(@Param("id") Long id);
}
