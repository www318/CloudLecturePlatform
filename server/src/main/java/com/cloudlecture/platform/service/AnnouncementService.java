package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.Announcement;
import com.cloudlecture.platform.mapper.AnnouncementMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AnnouncementService {

    @Autowired
    private AnnouncementMapper announcementMapper;

    public Announcement createAnnouncement(Announcement announcement) {
        announcementMapper.insert(announcement);
        return announcement;
    }

    public Announcement getAnnouncementById(Long id) {
        return announcementMapper.findById(id);
    }

    public List<Announcement> getCourseAnnouncements(Long courseId) {
        return announcementMapper.findByCourseIdWithCourseInfo(courseId);
    }

    public Announcement updateAnnouncement(Long id, Announcement announcement) {
        announcement.setId(id);
        announcementMapper.update(announcement);
        return announcementMapper.findById(id);
    }

    public void deleteAnnouncement(Long id) {
        announcementMapper.deleteById(id);
    }

    public List<Announcement> getAllAnnouncements() {
        return announcementMapper.findAll();
    }
}
