package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Announcement;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface AnnouncementMapper {

    int insert(Announcement announcement);

    int update(Announcement announcement);

    int deleteById(Long id);

    Announcement findById(Long id);

    List<Announcement> findByCourseId(Long courseId);

    List<Announcement> findAll();

    List<Announcement> findByCourseIdWithCourseInfo(Long courseId);
}
