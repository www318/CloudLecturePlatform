package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Favorite;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface FavoriteMapper {
    Favorite findById(@Param("id") Long id);
    List<Favorite> findByUserId(@Param("userId") Long userId);
    List<Favorite> findByLectureId(@Param("lectureId") Long lectureId);
    int insert(Favorite favorite);
    int deleteById(@Param("id") Long id);
}
