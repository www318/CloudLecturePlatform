package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.Student;
import com.cloudlecture.platform.entity.Teacher;
import com.cloudlecture.platform.entity.Class;
import com.cloudlecture.platform.mapper.StudentMapper;
import com.cloudlecture.platform.mapper.TeacherMapper;
import com.cloudlecture.platform.mapper.TeachingClassMapper;
import com.cloudlecture.platform.mapper.UserMapper;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.FriendshipService;
import com.cloudlecture.platform.service.UserSearchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/contacts")
public class ContactsController {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private TeachingClassMapper teachingClassMapper;

    @Autowired
    private FriendshipService friendshipService;

    @Autowired
    private UserSearchService userSearchService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping
    @RequiresRole({"admin", "teacher", "student"})
    public List<Map<String, Object>> getContacts(
            @RequestAttribute("userId") Long userId,
            @RequestAttribute("role") String role,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "q", required = false) String keyword) {
        
        System.out.println("=== getContacts called for userId: " + userId + " role: " + role + " ===");
        
        List<Map<String, Object>> contacts = new ArrayList<>();
        List<Long> friendIds = friendshipService.getAcceptedFriendIds(userId);
        
        if ("teacher".equals(role) || "admin".equals(role)) {
            // 老师：获取已添加为好友的学生
            for (Long friendId : friendIds) {
                Student student = studentMapper.findByUserId(friendId);
                if (student != null) {
                    Map<String, Object> contact = buildStudentContact(student, friendIds.contains(student.getUserId()));
                    contacts.add(contact);
                }
            }
        } else {
            // 学生：获取已添加为好友的老师
            for (Long friendId : friendIds) {
                Teacher teacher = teacherMapper.findByUserId(friendId);
                if (teacher != null) {
                    Long teacherUserId = jdbcTemplate.queryForObject(
                        "SELECT user_id FROM teachers WHERE id = ?", Long.class, teacher.getId());
                    Map<String, Object> contact = buildTeacherContact(teacher, teacherUserId, true);
                    contacts.add(contact);
                }
            }
        }
        
        if ("student".equals(type)) {
            contacts = contacts.stream().filter(c -> "学生".equals(c.get("role"))).toList();
        } else if ("teacher".equals(type)) {
            contacts = contacts.stream().filter(c -> "教师".equals(c.get("role"))).toList();
        }
        
        if (keyword != null && !keyword.isEmpty()) {
            final String kw = keyword.toLowerCase();
            contacts = contacts.stream()
                .filter(c -> ((String) c.get("name")).toLowerCase().contains(kw))
                .toList();
        }
        
        System.out.println("=== Returning " + contacts.size() + " contacts ===");
        return contacts;
    }

    @GetMapping("/students")
    @RequiresRole({"admin", "teacher"})
    public List<Map<String, Object>> getStudents(
            @RequestAttribute("userId") Long userId,
            @RequestAttribute("role") String role) {
        
        System.out.println("=== getStudents called for userId: " + userId + " role: " + role + " ===");
        
        List<Map<String, Object>> contacts = new ArrayList<>();
        List<Long> friendIds = friendshipService.getAcceptedFriendIds(userId);
        
        // 获取老师所教的班级
        Set<Long> myClassIds = new HashSet<>();
        if ("teacher".equals(role)) {
            List<Class> classes = teachingClassMapper.findByTeacherId(userId);
            for (Class clazz : classes) {
                myClassIds.add(clazz.getId());
            }
            System.out.println("=== Teacher's classes: " + myClassIds + " ===");
        }
        
        List<Student> students = studentMapper.findAll();
        for (Student student : students) {
            if (student.getUserId().equals(userId)) continue;
            
            boolean isMyStudent = student.getClassId() != null && myClassIds.contains(student.getClassId());
            boolean isFriend = friendIds.contains(student.getUserId());
            
            Map<String, Object> contact = buildStudentContact(student, isFriend);
            contact.put("canMessage", isMyStudent || isFriend);
            contact.put("isMyStudent", isMyStudent);
            contacts.add(contact);
        }
        
        System.out.println("=== Returning " + contacts.size() + " students ===");
        return contacts;
    }

    @GetMapping("/teachers")
    @RequiresRole({"admin", "teacher", "student"})
    public List<Map<String, Object>> getTeachers(
            @RequestAttribute("userId") Long userId,
            @RequestAttribute("role") String role,
            @RequestParam(value = "q", required = false) String keyword) {
        
        System.out.println("=== getTeachers called for userId: " + userId + " ===");
        
        List<Map<String, Object>> contacts = new ArrayList<>();
        List<Long> friendIds = friendshipService.getAcceptedFriendIds(userId);
        
        List<Teacher> teachers = teacherMapper.findAll();
        for (Teacher teacher : teachers) {
            Long teacherUserId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM teachers WHERE id = ?", Long.class, teacher.getId());
            if (teacherUserId.equals(userId)) continue;
            
            boolean isFriend = friendIds.contains(teacherUserId);
            boolean canMessage = "teacher".equals(role) || "admin".equals(role) || isFriend;
            
            Map<String, Object> contact = buildTeacherContact(teacher, teacherUserId, isFriend);
            contact.put("canMessage", canMessage); // 老师可发给自己学生，学生需要先加好友
            contacts.add(contact);
        }
        
        if (keyword != null && !keyword.isEmpty()) {
            final String kw = keyword.toLowerCase();
            contacts = contacts.stream()
                .filter(c -> ((String) c.get("name")).toLowerCase().contains(kw))
                .toList();
        }
        
        System.out.println("=== Returning " + contacts.size() + " teachers ===");
        return contacts;
    }

    @GetMapping("/all")
    @RequiresRole({"admin", "teacher", "student"})
    public List<Map<String, Object>> getAllContacts(
            @RequestAttribute("userId") Long userId,
            @RequestAttribute("role") String role,
            @RequestParam(value = "q", required = false) String keyword) {

        System.out.println("=== getAllContacts called for userId: " + userId + " role: " + role + " keyword: " + keyword + " ===");

        List<Map<String, Object>> contacts = new ArrayList<>();
        List<Long> friendIds = friendshipService.getAcceptedFriendIds(userId);

        // 获取老师所教的班级
        Set<Long> myClassIds = new HashSet<>();
        if ("teacher".equals(role)) {
            List<Class> classes = teachingClassMapper.findByTeacherId(userId);
            for (Class clazz : classes) {
                myClassIds.add(clazz.getId());
            }
        }

        if ("teacher".equals(role) || "admin".equals(role)) {
            // 老师：获取所有学生（标记是否是自己班级的）
            List<Student> students = studentMapper.findAll();
            for (Student student : students) {
                if (student.getUserId().equals(userId)) continue;

                boolean isMyStudent = student.getClassId() != null && myClassIds.contains(student.getClassId());
                boolean isFriend = friendIds.contains(student.getUserId());

                // 获取用户名用于搜索
                String username = userMapper.findUsernameById(student.getUserId());

                Map<String, Object> contact = buildStudentContact(student, isFriend);
                contact.put("username", username); // 添加用户名用于搜索
                contact.put("canMessage", isMyStudent || isFriend);
                contact.put("isMyStudent", isMyStudent);
                contacts.add(contact);
            }
        } else {
            // 学生：获取所有老师
            List<Teacher> teachers = teacherMapper.findAll();
            for (Teacher teacher : teachers) {
                Long teacherUserId = jdbcTemplate.queryForObject(
                    "SELECT user_id FROM teachers WHERE id = ?", Long.class, teacher.getId());
                if (teacherUserId.equals(userId)) continue;

                boolean isFriend = friendIds.contains(teacherUserId);

                // 获取用户名用于搜索
                String username = userMapper.findUsernameById(teacherUserId);

                Map<String, Object> contact = buildTeacherContact(teacher, teacherUserId, isFriend);
                contact.put("username", username); // 添加用户名用于搜索
                contact.put("canMessage", isFriend); // 学生需要先加好友
                contacts.add(contact);
            }
        }

        if (keyword != null && !keyword.isEmpty()) {
            final String kw = keyword.toLowerCase();
            contacts = contacts.stream()
                .filter(c -> ((String) c.get("name")).toLowerCase().contains(kw))
                .toList();
        }

        System.out.println("=== Returning " + contacts.size() + " all contacts ===");
        return contacts;
    }

    /**
     * 根据用户名搜索用户（仅使用 Elastic Search，支持用户名搜索）
     */
    @GetMapping("/search")
    @RequiresRole({"admin", "teacher", "student"})
    public List<Map<String, Object>> searchByUsername(
            @RequestAttribute("userId") Long userId,
            @RequestAttribute("role") String role,
            @RequestParam(value = "q", required = false) String keyword) {

        System.out.println("=== searchByUsername called for userId: " + userId + " keyword: " + keyword + " ===");

        List<Map<String, Object>> contacts = new ArrayList<>();

        if (keyword == null || keyword.trim().isEmpty()) {
            return contacts;
        }

        // 尝试使用 Elastic Search
        if (userSearchService.isAvailable()) {
            try {
                List<Map<String, Object>> esResults = userSearchService.searchByUsername(keyword.trim().toLowerCase());

                for (Map<String, Object> user : esResults) {
                    Long foundUserId = ((Number) user.get("userId")).longValue();
                    if (foundUserId.equals(userId)) continue; // 排除自己

                    String userRole = (String) user.get("role");
                    String username = (String) user.get("username");

                    System.out.println("[searchByUsername] Processing user: " + user);
                    System.out.println("[searchByUsername] userRole from ES: " + userRole);
                    System.out.println("[searchByUsername] current user role: " + role);
                    System.out.println("[searchByUsername] userId from ES: " + user.get("userId") + " type: " + (user.get("userId") != null ? user.get("userId").getClass().getName() : "null"));

                    // 根据当前用户角色过滤结果
                    if ("student".equals(role)) {
                        // 学生可以搜索老师和学生
                        if (!"教师".equals(userRole) && !"学生".equals(userRole)) {
                            continue;
                        }
                    } else if ("teacher".equals(role)) {
                        // 老师可以搜索学生和老师
                        if (!"学生".equals(userRole) && !"教师".equals(userRole)) {
                            continue;
                        }
                    }

                    // 过滤掉已经是好友的用户
                    boolean isFriend = friendshipService.getAcceptedFriendIds(userId).contains(foundUserId);
                    System.out.println("[searchByUsername] foundUserId: " + foundUserId + ", isFriend: " + isFriend);
                    if (isFriend) {
                        System.out.println("[searchByUsername] Skipping friend");
                        continue;
                    }

                    Map<String, Object> contact = buildContactFromUser(user, userRole);
                    contact.put("username", username);
                    contacts.add(contact);
                }

                System.out.println("=== Elastic Search found " + contacts.size() + " results ===");
                return contacts;
            } catch (Exception e) {
                System.err.println("Elastic Search failed, falling back to database: " + e.getMessage());
            }
        }

        // 降级到数据库搜索（只搜索用户名）
        final String kw = keyword.trim().toLowerCase();

        if ("teacher".equals(role) || "admin".equals(role)) {
            // 老师：搜索学生
            List<Student> students = studentMapper.findAll();
            for (Student student : students) {
                if (student.getUserId().equals(userId)) continue;

                String username = userMapper.findUsernameById(student.getUserId());

                // 只匹配用户名
                if (username != null && username.toLowerCase().contains(kw)) {
                    Map<String, Object> contact = buildStudentContact(student, false);
                    contact.put("username", username);
                    contacts.add(contact);
                }
            }
        } else {
            // 学生：搜索老师
            List<Teacher> teachers = teacherMapper.findAll();
            for (Teacher teacher : teachers) {
                Long teacherUserId = jdbcTemplate.queryForObject(
                    "SELECT user_id FROM teachers WHERE id = ?", Long.class, teacher.getId());
                if (teacherUserId.equals(userId)) continue;

                String username = userMapper.findUsernameById(teacherUserId);

                // 只匹配用户名
                if (username != null && username.toLowerCase().contains(kw)) {
                    Map<String, Object> contact = buildTeacherContact(teacher, teacherUserId, false);
                    contact.put("username", username);
                    contacts.add(contact);
                }
            }
        }

        System.out.println("=== Returning " + contacts.size() + " search results ===");
        return contacts;
    }

    private Map<String, Object> buildContactFromUser(Map<String, Object> user, String userRole) {
        Map<String, Object> contact = new HashMap<>();
        Long userId = ((Number) user.get("userId")).longValue();
        contact.put("userId", userId);

        if ("学生".equals(userRole)) {
            contact.put("id", String.valueOf(userId));
            contact.put("name", user.get("name"));
            contact.put("role", "学生");
            contact.put("group", "软件学院");
            contact.put("avatar", user.get("avatar"));
        } else {
            contact.put("id", "T" + user.get("teacherId"));
            contact.put("name", user.get("name"));
            contact.put("role", "教师");
            contact.put("group", user.get("level") != null ? "等级" + user.get("level") : "教师");
            contact.put("avatar", user.get("avatar"));
        }
        return contact;
    }

    private Map<String, Object> buildStudentContact(Student student, boolean isFriend) {
        Map<String, Object> contact = new HashMap<>();
        contact.put("id", String.valueOf(student.getUserId()));
        contact.put("name", student.getName());
        contact.put("role", "学生");
        contact.put("group", "软件学院 " + (student.getLevel() != null ? student.getLevel() : 1) + "班");
        contact.put("avatar", student.getAvatar());
        contact.put("userId", student.getUserId());
        contact.put("isFriend", isFriend);
        return contact;
    }

    private Map<String, Object> buildTeacherContact(Teacher teacher, Long teacherUserId, boolean isFriend) {
        Map<String, Object> contact = new HashMap<>();
        contact.put("id", "T" + teacher.getId());
        contact.put("name", teacher.getName());
        contact.put("role", "教师");
        contact.put("group", teacher.getLevel() != null ? "等级" + teacher.getLevel() : "教师");
        contact.put("avatar", teacher.getAvatar());
        contact.put("userId", teacherUserId);
        contact.put("isFriend", isFriend);
        return contact;
    }
}
