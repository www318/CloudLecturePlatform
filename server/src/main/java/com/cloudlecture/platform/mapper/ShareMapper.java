package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Share;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ShareMapper {
    int insert(Share share);
    int update(Share share);
    int deleteById(Long id);
    Share findById(Long id);
    List<Share> findAll();
    List<Share> findByLectureId(Long lectureId);
    List<Share> findByStudentId(Long studentId);
}
