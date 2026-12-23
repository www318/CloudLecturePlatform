package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.Lecture;
import com.cloudlecture.platform.mapper.AnnotationMapper;
import com.cloudlecture.platform.mapper.LectureMapper;
import com.cloudlecture.platform.mapper.VideoNoteMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LectureService {

    private final LectureMapper lectureMapper;
    private final AnnotationMapper annotationMapper;
    private final VideoNoteMapper videoNoteMapper;

    public LectureService(LectureMapper lectureMapper, AnnotationMapper annotationMapper, VideoNoteMapper videoNoteMapper) {
        this.lectureMapper = lectureMapper;
        this.annotationMapper = annotationMapper;
        this.videoNoteMapper = videoNoteMapper;
    }

    public Lecture getLectureById(Long id) {
        Lecture lecture = lectureMapper.findById(id);
        if (lecture != null) {
            lectureMapper.incrementViewCount(id);
        }
        return lecture;
    }

    public List<Lecture> getLecturesByCourseId(Long courseId) {
        return lectureMapper.findByCourseId(courseId);
    }

    public List<Lecture> getAllLectures() {
        return lectureMapper.findAll();
    }

    public List<Lecture> searchLectures(String keyword) {
        return lectureMapper.findAll().stream()
                .filter(l -> {
                    boolean titleMatch = l.getTitle() != null && l.getTitle().toLowerCase().contains(keyword.toLowerCase());
                    boolean filenameMatch = l.getOriginalFilename() != null && l.getOriginalFilename().toLowerCase().contains(keyword.toLowerCase());
                    return titleMatch || filenameMatch;
                })
                .toList();
    }

    public void incrementViewCount(Long id) {
        lectureMapper.incrementViewCount(id);
    }
}
