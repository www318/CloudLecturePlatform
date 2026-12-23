package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.Class;
import com.cloudlecture.platform.entity.ClassStudent;
import com.cloudlecture.platform.entity.Student;
import com.cloudlecture.platform.mapper.ClassStudentMapper;
import com.cloudlecture.platform.mapper.StudentMapper;
import com.cloudlecture.platform.mapper.TeachingClassMapper;
import com.cloudlecture.platform.mapper.TeacherMapper;
import com.cloudlecture.platform.mapper.UserMapper;
import com.cloudlecture.platform.security.RequiresRole;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/admin/classes")
public class ClassController {

    @Autowired
    private TeachingClassMapper teachingClassMapper;

    @Autowired
    private ClassStudentMapper classStudentMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private UserMapper userMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> getClasses() {
        List<Map<String, Object>> classes = new ArrayList<>();
        
        List<Class> classList = teachingClassMapper.findAll();
        for (Class clazz : classList) {
            Map<String, Object> c = new HashMap<>();
            c.put("id", clazz.getId());
            c.put("name", clazz.getName());
            c.put("description", clazz.getDescription());
            c.put("studentCount", clazz.getStudentCount() != null ? clazz.getStudentCount() : 0);
            c.put("teacherId", clazz.getTeacherId());
            c.put("courseId", clazz.getCourseId());
            c.put("lectures", parseJson(clazz.getLectures()));
            c.put("videos", parseJson(clazz.getVideos()));
            classes.add(c);
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("list", classes);
        return result;
    }

    @PostMapping
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> createClass(@RequestBody Map<String, Object> data) {
        Class clazz = new Class();
        clazz.setName((String) data.get("name"));
        clazz.setDescription((String) data.get("description"));
        clazz.setStatus((String) data.getOrDefault("status", "active"));
        clazz.setStudentCount(0);
        
        teachingClassMapper.insert(clazz);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("id", clazz.getId());
        return result;
    }

    @PutMapping("/{classId}")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> updateClass(@PathVariable Long classId, @RequestBody Map<String, Object> data) {
        Class clazz = teachingClassMapper.findById(classId);
        if (clazz == null) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "班级不存在");
            return result;
        }
        
        if (data.get("name") != null) {
            clazz.setName((String) data.get("name"));
        }
        if (data.get("description") != null) {
            clazz.setDescription((String) data.get("description"));
        }
        if (data.get("status") != null) {
            clazz.setStatus((String) data.get("status"));
        }
        
        teachingClassMapper.update(clazz);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        return result;
    }

    @DeleteMapping("/{classId}")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> deleteClass(@PathVariable Long classId) {
        teachingClassMapper.deleteById(classId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        return result;
    }

    private List<Map<String, Object>> parseJson(Object json) {
        if (json == null) return new ArrayList<>();
        try {
            return objectMapper.readValue(json.toString(), new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    @GetMapping("/stats")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalStudents", studentMapper.findAll().size());
        
        Map<String, Object> result = new HashMap<>();
        result.put("data", stats);
        return result;
    }

    @GetMapping("/{classId}/students")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> getClassStudents(@PathVariable Long classId) {
        List<Map<String, Object>> students = new ArrayList<>();
        
        List<ClassStudent> classStudents = classStudentMapper.findByClassId(classId);
        for (ClassStudent cs : classStudents) {
            Student student = studentMapper.findById(cs.getStudentId());
            if (student != null) {
                Map<String, Object> stu = new HashMap<>();
                stu.put("id", student.getId());
                stu.put("userId", student.getUserId());
                stu.put("name", student.getName());
                stu.put("avatar", student.getAvatar());
                stu.put("level", student.getLevel());
                stu.put("username", userMapper.findUsernameById(student.getUserId()));
                students.add(stu);
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("list", students);
        return result;
    }

    @PostMapping("/{classId}/students/import")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> importStudents(@PathVariable Long classId, @RequestBody Map<String, Object> data) {
        List<String> usernames = (List<String>) data.get("usernames");
        Map<String, Object> result = new HashMap<>();
        
        if (usernames == null || usernames.isEmpty()) {
            result.put("success", false);
            result.put("message", "请提供用户名列表");
            return result;
        }
        
        int addedCount = 0;
        int existedCount = 0;
        
        for (String username : usernames) {
            Long userId = userMapper.findIdByUsername(username);
            if (userId == null) {
                continue;
            }
            
            Student student = studentMapper.findByUserId(userId);
            if (student == null) {
                continue;
            }
            
            // 检查是否已在班级中
            ClassStudent existing = classStudentMapper.findByClassIdAndStudentId(classId, student.getId());
            if (existing != null) {
                existedCount++;
                continue;
            }
            
            // 添加学生到班级
            ClassStudent classStudent = new ClassStudent();
            classStudent.setClassId(classId);
            classStudent.setStudentId(student.getId());
            classStudent.setStatus("active");
            classStudent.setJoinedAt(java.time.LocalDateTime.now());
            classStudentMapper.insert(classStudent);
            addedCount++;
        }
        
        // 更新班级学生数量
        Class clazz = teachingClassMapper.findById(classId);
        if (clazz != null) {
            int total = classStudentMapper.countByClassId(classId);
            clazz.setStudentCount(total);
            teachingClassMapper.update(clazz);
        }
        
        result.put("success", true);
        result.put("added", addedCount);
        result.put("existed", existedCount);
        result.put("message", "成功添加 " + addedCount + " 名学生" + (existedCount > 0 ? "，" + existedCount + " 名已存在" : ""));
        return result;
    }

    @DeleteMapping("/{classId}/students/{studentId}")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> removeStudent(@PathVariable Long classId, @PathVariable Long studentId) {
        classStudentMapper.deleteByClassIdAndStudentId(classId, studentId);
        
        // 更新班级学生数量
        Class clazz = teachingClassMapper.findById(classId);
        if (clazz != null) {
            int total = classStudentMapper.countByClassId(classId);
            clazz.setStudentCount(total);
            teachingClassMapper.update(clazz);
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        return result;
    }

    @PostMapping("/{classId}/students/batch")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> addStudentBatch(@PathVariable Long classId, @RequestBody Map<String, Object> data) {
        List<Map<String, Object>> studentsData = (List<Map<String, Object>>) data.get("students");
        Map<String, Object> result = new HashMap<>();
        
        if (studentsData == null || studentsData.isEmpty()) {
            result.put("success", false);
            result.put("message", "请提供学生列表");
            return result;
        }
        
        int addedCount = 0;
        
        for (Map<String, Object> studentInfo : studentsData) {
            Object studentIdObj = studentInfo.get("studentId");
            if (studentIdObj == null) {
                continue;
            }
            
            Long studentId = ((Number) studentIdObj).longValue();
            
            // 检查是否已在班级中
            ClassStudent existing = classStudentMapper.findByClassIdAndStudentId(classId, studentId);
            if (existing != null) {
                continue;
            }
            
            ClassStudent classStudent = new ClassStudent();
            classStudent.setClassId(classId);
            classStudent.setStudentId(studentId);
            classStudent.setStatus("active");
            classStudent.setJoinedAt(java.time.LocalDateTime.now());
            classStudentMapper.insert(classStudent);
            addedCount++;
        }
        
        // 更新班级学生数量
        Class clazz = teachingClassMapper.findById(classId);
        if (clazz != null) {
            int total = classStudentMapper.countByClassId(classId);
            clazz.setStudentCount(total);
            teachingClassMapper.update(clazz);
        }
        
        result.put("success", true);
        result.put("added", addedCount);
        return result;
    }

    @PostMapping("/{classId}/lectures")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> addClassLectures(@PathVariable Long classId, @RequestBody Map<String, Object> data) {
        Class clazz = teachingClassMapper.findById(classId);
        if (clazz == null) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "班级不存在");
            return result;
        }

        try {
            List<Map<String, Object>> lectures = new ArrayList<>();
            if (clazz.getLectures() != null && !clazz.getLectures().isEmpty()) {
                lectures = objectMapper.readValue(clazz.getLectures(), new TypeReference<List<Map<String, Object>>>() {});
            }

            List<Map<String, Object>> newLectures = (List<Map<String, Object>>) data.get("lectures");
            if (newLectures != null) {
                for (Map<String, Object> lecture : newLectures) {
                    lecture.put("addedAt", LocalDateTime.now().toString());
                    lectures.add(lecture);
                }
            }

            clazz.setLectures(objectMapper.writeValueAsString(lectures));
            teachingClassMapper.update(clazz);

            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("lectures", lectures);
            return result;
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", e.getMessage());
            return result;
        }
    }

    @DeleteMapping("/{classId}/lectures/{lectureId}")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> deleteClassLecture(@PathVariable Long classId, @PathVariable String lectureId) {
        Class clazz = teachingClassMapper.findById(classId);
        if (clazz == null) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "班级不存在");
            return result;
        }

        try {
            List<Map<String, Object>> lectures = new ArrayList<>();
            if (clazz.getLectures() != null && !clazz.getLectures().isEmpty()) {
                lectures = objectMapper.readValue(clazz.getLectures(), new TypeReference<List<Map<String, Object>>>() {});
            }

            lectures.removeIf(l -> lectureId.equals(l.get("id")));
            clazz.setLectures(objectMapper.writeValueAsString(lectures));
            teachingClassMapper.update(clazz);

            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("lectures", lectures);
            return result;
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", e.getMessage());
            return result;
        }
    }

    @PostMapping("/{classId}/videos")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> addClassVideos(@PathVariable Long classId, @RequestBody Map<String, Object> data) {
        Class clazz = teachingClassMapper.findById(classId);
        if (clazz == null) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "班级不存在");
            return result;
        }

        try {
            List<Map<String, Object>> videos = new ArrayList<>();
            if (clazz.getVideos() != null && !clazz.getVideos().isEmpty()) {
                videos = objectMapper.readValue(clazz.getVideos(), new TypeReference<List<Map<String, Object>>>() {});
            }

            List<Map<String, Object>> newVideos = (List<Map<String, Object>>) data.get("videos");
            if (newVideos != null) {
                for (Map<String, Object> video : newVideos) {
                    video.put("addedAt", LocalDateTime.now().toString());
                    videos.add(video);
                }
            }

            clazz.setVideos(objectMapper.writeValueAsString(videos));
            teachingClassMapper.update(clazz);

            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("videos", videos);
            return result;
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", e.getMessage());
            return result;
        }
    }

    @DeleteMapping("/{classId}/videos/{videoId}")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> deleteClassVideo(@PathVariable Long classId, @PathVariable String videoId) {
        Class clazz = teachingClassMapper.findById(classId);
        if (clazz == null) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "班级不存在");
            return result;
        }

        try {
            List<Map<String, Object>> videos = new ArrayList<>();
            if (clazz.getVideos() != null && !clazz.getVideos().isEmpty()) {
                videos = objectMapper.readValue(clazz.getVideos(), new TypeReference<List<Map<String, Object>>>() {});
            }

            videos.removeIf(v -> videoId.equals(v.get("id")));
            clazz.setVideos(objectMapper.writeValueAsString(videos));
            teachingClassMapper.update(clazz);

            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("videos", videos);
            return result;
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", e.getMessage());
            return result;
        }
    }

    @GetMapping("/{classId}/materials")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getClassMaterials(@PathVariable Long classId) {
        Class clazz = teachingClassMapper.findById(classId);
        Map<String, Object> result = new HashMap<>();
        
        if (clazz == null) {
            result.put("success", false);
            result.put("message", "班级不存在");
            return result;
        }

        result.put("success", true);
        result.put("lectures", parseJson(clazz.getLectures()));
        result.put("videos", parseJson(clazz.getVideos()));
        return result;
    }

    @PostMapping("/{classId}/course")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> assignCourse(@PathVariable Long classId, @RequestBody Map<String, Object> data) {
        Class clazz = teachingClassMapper.findById(classId);
        Map<String, Object> result = new HashMap<>();
        
        if (clazz == null) {
            result.put("success", false);
            result.put("message", "班级不存在");
            return result;
        }
        
        Long courseId = ((Number) data.get("courseId")).longValue();
        clazz.setCourseId(courseId);
        clazz.setUpdatedAt(java.time.LocalDateTime.now());
        teachingClassMapper.update(clazz);
        
        result.put("success", true);
        result.put("message", "课程已绑定到班级");
        result.put("courseId", courseId);
        return result;
    }

    @DeleteMapping("/{classId}/course")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> removeCourse(@PathVariable Long classId) {
        Class clazz = teachingClassMapper.findById(classId);
        Map<String, Object> result = new HashMap<>();
        
        if (clazz == null) {
            result.put("success", false);
            result.put("message", "班级不存在");
            return result;
        }
        
        clazz.setCourseId(null);
        clazz.setUpdatedAt(java.time.LocalDateTime.now());
        teachingClassMapper.update(clazz);
        
        result.put("success", true);
        result.put("message", "已解除课程绑定");
        return result;
    }

    @GetMapping("/{classId}/course")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getClassCourse(@PathVariable Long classId) {
        Class clazz = teachingClassMapper.findById(classId);
        Map<String, Object> result = new HashMap<>();
        
        if (clazz == null) {
            result.put("success", false);
            result.put("message", "班级不存在");
            return result;
        }
        
        result.put("success", true);
        result.put("courseId", clazz.getCourseId());
        return result;
    }
}
