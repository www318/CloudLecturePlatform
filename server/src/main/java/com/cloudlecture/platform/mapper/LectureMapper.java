package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Lecture;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface LectureMapper {
    Lecture findById(@Param("id") Long id);
    List<Lecture> findAll();
    List<Lecture> findByCourseId(@Param("courseId") Long courseId);
    List<Lecture> findByUserId(@Param("userId") Long userId);
    List<Lecture> findPending();
    List<Lecture> findApproved();
    List<Lecture> findByStatus(@Param("status") String status);
    int insert(Lecture lecture);
    int update(Lecture lecture);
    int approve(@Param("id") Long id, @Param("approvedBy") Long approvedBy);
    int reject(@Param("id") Long id, @Param("rejectReason") String rejectReason);
    int addVideos(@Param("id") Long id, @Param("videosJson") String videosJson);
    int deleteById(@Param("id") Long id);
    int incrementViewCount(@Param("id") Long id);
}
