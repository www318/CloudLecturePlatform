package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.Announcement;
import com.cloudlecture.platform.entity.Course;
import com.cloudlecture.platform.entity.Student;
import com.cloudlecture.platform.mapper.AnnouncementMapper;
import com.cloudlecture.platform.mapper.CourseMapper;
import com.cloudlecture.platform.mapper.GradeMapper;
import com.cloudlecture.platform.mapper.StudentMapper;
import com.cloudlecture.platform.security.RequiresRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/rank")
public class RankController {

    @Autowired
    private AnnouncementMapper announcementMapper;

    @Autowired
    private CourseMapper courseMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private GradeMapper gradeMapper;

    @GetMapping("/anno")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getAnnoRank(@RequestAttribute("userId") Long userId) {
        List<Map<String, Object>> rankList = new ArrayList<>();
        
        List<Announcement> announcements = announcementMapper.findAll();
        Map<Long, Integer> courseCounts = new HashMap<>();
        for (Announcement ann : announcements) {
            courseCounts.merge(ann.getCourseId(), 1, Integer::sum);
        }
        
        List<Map.Entry<Long, Integer>> sorted = new ArrayList<>(courseCounts.entrySet());
        sorted.sort((a, b) -> b.getValue() - a.getValue());
        
        int rank = 1;
        for (Map.Entry<Long, Integer> entry : sorted) {
            if (rank > 5) break;
            Map<String, Object> item = new HashMap<>();
            item.put("rank", rank++);
            Course course = courseMapper.findById(entry.getKey());
            item.put("name", course != null ? course.getName() : "课程 " + entry.getKey());
            item.put("count", entry.getValue());
            item.put("isMe", entry.getKey().equals(userId));
            rankList.add(item);
        }
        
        if (rankList.isEmpty()) {
            for (int i = 1; i <= 5; i++) {
                Map<String, Object> item = new HashMap<>();
                item.put("rank", i);
                item.put("name", "课程 " + i);
                item.put("count", 10 - i);
                item.put("isMe", false);
                rankList.add(item);
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "success");
        result.put("data", rankList);
        return result;
    }

    @GetMapping("/study")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getStudyRank(@RequestAttribute("userId") Long userId) {
        List<Map<String, Object>> rankList = new ArrayList<>();
        
        List<Student> students = studentMapper.findAll();
        List<Map<String, Object>> studentStats = new ArrayList<>();
        
        for (Student student : students) {
            Map<String, Object> stat = new HashMap<>();
            stat.put("name", student.getName());
            stat.put("studyHours", 20 + new Random().nextInt(50));
            stat.put("completedCourses", new Random().nextInt(10) + 1);
            stat.put("avatar", student.getAvatar());
            studentStats.add(stat);
        }
        
        studentStats.sort((a, b) -> ((Integer) b.get("studyHours")) - ((Integer) a.get("studyHours")));
        
        int rank = 1;
        for (Map<String, Object> stat : studentStats) {
            if (rank > 5) break;
            Map<String, Object> item = new HashMap<>();
            item.put("rank", rank++);
            item.put("name", stat.get("name"));
            item.put("studyHours", stat.get("studyHours"));
            item.put("completedCourses", stat.get("completedCourses"));
            item.put("avatar", stat.get("avatar"));
            rankList.add(item);
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "success");
        result.put("data", rankList);
        return result;
    }

    @GetMapping("/lectures")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getLectureRank(@RequestAttribute("userId") Long userId) {
        List<Map<String, Object>> rankList = new ArrayList<>();
        
        List<Course> courses = courseMapper.findPublishedCourses();
        List<Map<String, Object>> courseStats = new ArrayList<>();
        
        for (Course course : courses) {
            Map<String, Object> stat = new HashMap<>();
            stat.put("title", course.getName());
            stat.put("views", 100 + new Random().nextInt(500));
            courseStats.add(stat);
        }
        
        courseStats.sort((a, b) -> ((Integer) b.get("views")) - ((Integer) a.get("views")));
        
        int rank = 1;
        for (Map<String, Object> stat : courseStats) {
            if (rank > 5) break;
            Map<String, Object> item = new HashMap<>();
            item.put("rank", rank++);
            item.put("title", stat.get("title"));
            item.put("views", stat.get("views"));
            rankList.add(item);
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "success");
        result.put("data", rankList);
        return result;
    }
}
