package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface CommentMapper {
    Comment findById(@Param("id") Long id);
    List<Comment> findByLectureId(@Param("lectureId") Long lectureId);
    List<Comment> findByUserId(@Param("userId") Long userId);
    int insert(Comment comment);
    int update(Comment comment);
    int deleteById(@Param("id") Long id);
}
