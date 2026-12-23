package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.Announcement;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.AnnouncementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/announcements")
public class AnnouncementController {

    @Autowired
    private AnnouncementService announcementService;

    @GetMapping("/{id}")
    public ResponseEntity<Announcement> getAnnouncementById(@PathVariable Long id) {
        Announcement announcement = announcementService.getAnnouncementById(id);
        if (announcement == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(announcement);
    }

    @GetMapping("/courses/{courseId}")
    public ResponseEntity<List<Announcement>> getCourseAnnouncements(@PathVariable Long courseId) {
        List<Announcement> announcements = announcementService.getCourseAnnouncements(courseId);
        return ResponseEntity.ok(announcements);
    }

    @GetMapping
    @RequiresRole({"admin", "teacher", "student"})
    public ResponseEntity<List<Announcement>> getAllAnnouncements() {
        List<Announcement> announcements = announcementService.getAllAnnouncements();
        return ResponseEntity.ok(announcements);
    }

    @PostMapping
    @RequiresRole({"admin", "teacher"})
    public ResponseEntity<Announcement> createAnnouncement(@RequestBody Announcement announcement) {
        Announcement created = announcementService.createAnnouncement(announcement);
        return ResponseEntity.ok(created);
    }

    @PutMapping("/{id}")
    @RequiresRole({"admin", "teacher"})
    public ResponseEntity<Announcement> updateAnnouncement(@PathVariable Long id, @RequestBody Announcement announcement) {
        Announcement updated = announcementService.updateAnnouncement(id, announcement);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @RequiresRole({"admin", "teacher"})
    public ResponseEntity<java.util.Map<String, Object>> deleteAnnouncement(@PathVariable Long id) {
        announcementService.deleteAnnouncement(id);
        java.util.Map<String, Object> response = new java.util.HashMap<>();
        response.put("message", "删除成功");
        return ResponseEntity.ok(response);
    }
}
