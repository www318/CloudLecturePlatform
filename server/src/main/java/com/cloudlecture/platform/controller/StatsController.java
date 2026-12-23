package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.*;
import com.cloudlecture.platform.mapper.*;
import com.cloudlecture.platform.security.RequiresRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/stats")
public class StatsController {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private CourseMapper courseMapper;

    @Autowired
    private EnrollmentMapper enrollmentMapper;

    @Autowired
    private HomeworkMapper homeworkMapper;

    @Autowired
    private SubmissionMapper submissionMapper;

    @Autowired
    private GradeMapper gradeMapper;

    @GetMapping("/overview")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getOverview() {
        Map<String, Object> response = new HashMap<>();
        response.put("activeUsers", 128);
        response.put("maxStudyHours", 8);
        response.put("newAnnotations", 256);
        response.put("totalCourses", courseMapper.findAll().size());
        response.put("totalStudents", studentMapper.findAll().size());
        response.put("totalTeachers", teacherMapper.findAll().size());
        return response;
    }

    @GetMapping("/homework/{courseId}")
    @RequiresRole({"admin", "teacher", "student"})
    public List<Map<String, Object>> getCourseHomeworkStats(@PathVariable Long courseId) {
        List<Homework> homeworkList = homeworkMapper.findByCourseId(courseId);
        List<Map<String, Object>> homeworkStats = new ArrayList<>();

        for (Homework hw : homeworkList) {
            Map<String, Object> hwStat = new HashMap<>();
            hwStat.put("id", hw.getId());
            hwStat.put("title", hw.getTitle());
            hwStat.put("deadline", hw.getDeadline());
            int submittedCount = submissionMapper.countByHomeworkId(hw.getId());
            hwStat.put("submittedCount", submittedCount);
            hwStat.put("totalStudents", enrollmentMapper.countByCourseId(courseId));
            homeworkStats.add(hwStat);
        }

        return homeworkStats;
    }

    @GetMapping("/courses/popular")
    public List<Map<String, Object>> getPopularCourses() {
        List<Course> courses = courseMapper.findPublishedCourses();
        List<Map<String, Object>> popularList = new ArrayList<>();

        for (Course course : courses) {
            Map<String, Object> courseInfo = new HashMap<>();
            courseInfo.put("id", course.getId());
            courseInfo.put("name", course.getName());
            courseInfo.put("description", course.getDescription());
            courseInfo.put("studentCount", enrollmentMapper.countByCourseId(course.getId()));
            courseInfo.put("homeworkCount", homeworkMapper.findByCourseId(course.getId()).size());
            Teacher teacher = teacherMapper.findById(course.getTeacherId());
            courseInfo.put("teacherName", teacher != null ? teacher.getName() : "未知");
            popularList.add(courseInfo);
        }

        popularList.sort((a, b) -> ((Integer) b.get("studentCount")) - ((Integer) a.get("studentCount")));
        return popularList;
    }

    @GetMapping("/students/learning")
    @RequiresRole({"admin", "teacher"})
    public List<Map<String, Object>> getStudentLearningStats() {
        List<Student> students = studentMapper.findAll();
        List<Map<String, Object>> studentStats = new ArrayList<>();

        for (Student student : students) {
            Map<String, Object> stat = new HashMap<>();
            stat.put("id", student.getId());
            stat.put("name", student.getName());
            stat.put("level", student.getLevel());
            stat.put("enrolledCourses", enrollmentMapper.findByStudentId(student.getId()).size());

            User user = userMapper.findById(student.getUserId());
            stat.put("username", user != null ? user.getUsername() : "");

            List<Grade> grades = gradeMapper.findByStudentId(student.getId());
            double avgScore = grades.stream().mapToDouble(g -> g.getScore().doubleValue()).average().orElse(0);
            stat.put("averageScore", Math.round(avgScore * 10) / 10.0);

            studentStats.add(stat);
        }

        return studentStats;
    }

    @GetMapping("/platform")
    @RequiresRole({"admin"})
    public Map<String, Object> getPlatformStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", userMapper.findAll().size());
        stats.put("totalLectures", courseMapper.findAll().size());
        int totalEnrollments = 0;
        List<Course> courses = courseMapper.findAll();
        for (Course course : courses) {
            totalEnrollments += enrollmentMapper.countByCourseId(course.getId());
        }
        stats.put("totalViews", totalEnrollments * 15);
        stats.put("storageUsage", 38.5);
        return stats;
    }

    @GetMapping("/subjects")
    @RequiresRole({"admin"})
    public List<Map<String, Object>> getSubjectStats() {
        List<Map<String, Object>> subjects = new ArrayList<>();
        List<Course> courses = courseMapper.findAll();
        
        Map<String, Integer> subjectCounts = new HashMap<>();
        for (Course course : courses) {
            String name = course.getName();
            int len = Math.min(4, name.length());
            String subject = len > 0 ? name.substring(0, len) : "其他";
            subjectCounts.put(subject, subjectCounts.getOrDefault(subject, 0) + 1);
        }
        
        int totalViews = 0;
        for (Course course : courses) {
            totalViews += enrollmentMapper.countByCourseId(course.getId()) * 10;
        }
        
        int index = 0;
        for (Map.Entry<String, Integer> entry : subjectCounts.entrySet()) {
            Map<String, Object> s = new HashMap<>();
            s.put("name", entry.getKey() + "相关课程");
            s.put("lectures", entry.getValue());
            s.put("views", totalViews / Math.max(1, subjectCounts.size()));
            subjects.add(s);
            if (++index >= 5) break;
        }
        
        if (subjects.isEmpty()) {
            Map<String, Object> s = new HashMap<>();
            s.put("name", "综合课程");
            s.put("lectures", courses.size());
            s.put("views", totalViews);
            subjects.add(s);
        }
        
        return subjects;
    }

    @GetMapping("/users")
    @RequiresRole({"admin"})
    public List<Map<String, Object>> getUserStats() {
        List<Map<String, Object>> users = new ArrayList<>();
        
        List<Teacher> teachers = teacherMapper.findAll();
        for (int i = 0; i < Math.min(3, teachers.size()); i++) {
            Teacher teacher = teachers.get(i);
            User user = userMapper.findById(teacher.getUserId());
            Map<String, Object> u = new HashMap<>();
            u.put("username", teacher.getName());
            u.put("role", "教师");
            u.put("upload", homeworkMapper.findByCourseId(teacher.getId()).size() * 3);
            u.put("view", enrollmentMapper.countByStudentId(teacher.getId()) * 15);
            u.put("download", 50 + i * 20);
            users.add(u);
        }
        
        if (users.size() < 3) {
            List<Student> students = studentMapper.findAll();
            for (int i = 0; i < Math.min(3 - users.size(), students.size()); i++) {
                Student student = students.get(i);
                User user = userMapper.findById(student.getUserId());
                Map<String, Object> u = new HashMap<>();
                u.put("username", student.getName());
                u.put("role", "学生");
                u.put("upload", 0);
                u.put("view", 50 + i * 20);
                u.put("download", 10 + i * 5);
                users.add(u);
            }
        }
        
        return users;
    }

    @GetMapping("/charts/overall")
    @RequiresRole({"admin"})
    public Map<String, Object> getOverallChartData() {
        Map<String, Object> data = new HashMap<>();
        List<String> dates = new ArrayList<>();
        List<Integer> visits = new ArrayList<>();
        List<Integer> downloads = new ArrayList<>();
        List<Integer> uploads = new ArrayList<>();
        
        java.time.LocalDate today = java.time.LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            dates.add(String.format("%02d-%02d", today.getMonthValue(), today.getDayOfMonth() - i));
            visits.add(800 + (int)(Math.random() * 1600));
            downloads.add(200 + (int)(Math.random() * 900));
            uploads.add(15 + (int)(Math.random() * 35));
        }
        
        data.put("dates", dates.toArray(new String[0]));
        data.put("visits", visits.toArray(new Integer[0]));
        data.put("downloads", downloads.toArray(new Integer[0]));
        data.put("uploads", uploads.toArray(new Integer[0]));
        return data;
    }

    @GetMapping("/charts/teacher-rank")
    @RequiresRole({"admin"})
    public Map<String, Object> getTeacherRankData() {
        Map<String, Object> data = new HashMap<>();
        List<String> names = new ArrayList<>();
        List<Integer> scores = new ArrayList<>();
        
        List<Teacher> teachers = teacherMapper.findAll();
        for (Teacher teacher : teachers) {
            names.add(teacher.getName());
            int courseCount = courseMapper.findByTeacherId(teacher.getId()).size();
            int studentCount = 0;
            for (Course course : courseMapper.findByTeacherId(teacher.getId())) {
                studentCount += enrollmentMapper.countByCourseId(course.getId());
            }
            int score = courseCount * 20 + studentCount * 2;
            scores.add(Math.min(score, 100));
            if (names.size() >= 5) break;
        }
        
        data.put("names", names.toArray(new String[0]));
        data.put("scores", scores.toArray(new Integer[0]));
        return data;
    }
}
