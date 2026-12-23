package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.CourseFavorite;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface CourseFavoriteMapper {
    List<CourseFavorite> findByUserId(@Param("userId") Long userId);
    List<CourseFavorite> findByCourseId(@Param("courseId") Long courseId);
    CourseFavorite findByCourseIdAndUserId(@Param("courseId") Long courseId, @Param("userId") Long userId);
    int insert(CourseFavorite favorite);
    int deleteById(@Param("id") Long id);
    int deleteByCourseIdAndUserId(@Param("courseId") Long courseId, @Param("userId") Long userId);
}
