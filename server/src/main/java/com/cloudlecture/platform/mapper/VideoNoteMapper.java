package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.VideoNote;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface VideoNoteMapper {
    VideoNote findById(@Param("id") Long id);
    List<VideoNote> findByLectureId(@Param("lectureId") Long lectureId);
    List<VideoNote> findByLectureAndUser(@Param("lectureId") Long lectureId, @Param("userId") Long userId);
    int insert(VideoNote videoNote);
    int update(VideoNote videoNote);
    int deleteById(@Param("id") Long id);
}
