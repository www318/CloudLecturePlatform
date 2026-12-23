package com.cloudlecture.platform.controller;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.cloudlecture.platform.entity.*;
import com.cloudlecture.platform.mapper.*;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.WebSocketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private AdminMapper adminMapper;

    @Autowired
    private CourseMapper courseMapper;

    @Autowired
    private LectureMapper lectureMapper;

    @Autowired
    private EnrollmentMapper enrollmentMapper;

    @Autowired
    private ElasticsearchClient elasticsearchClient;

    @Autowired
    private WebSocketService webSocketService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping("/users")
    @RequiresRole({"admin"})
    public List<Map<String, Object>> getAllUsers() {
        List<Map<String, Object>> userList = new ArrayList<>();
        
        List<User> users = userMapper.findAll();
        for (User user : users) {
            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("id", user.getId());
            userInfo.put("username", user.getUsername());
            userInfo.put("role", user.getRole());
            userInfo.put("createdAt", user.getCreatedAt() != null ? user.getCreatedAt().toString() : "");
            
            String name = "";
            if ("student".equals(user.getRole())) {
                Student s = studentMapper.findByUserId(user.getId());
                if (s != null) {
                    name = s.getName();
                    userInfo.put("level", s.getLevel());
                }
            } else if ("teacher".equals(user.getRole())) {
                Teacher t = teacherMapper.findByUserId(user.getId());
                if (t != null) {
                    name = t.getName();
                    userInfo.put("level", t.getLevel());
                }
            } else if ("admin".equals(user.getRole())) {
                Admin a = adminMapper.findByUserId(user.getId());
                if (a != null) {
                    name = a.getName();
                    userInfo.put("level", a.getLevel());
                }
            }
            userInfo.put("name", name);
            userList.add(userInfo);
        }
        
        return userList;
    }

    @GetMapping("/courses")
    @RequiresRole({"admin"})
    public List<Map<String, Object>> getAllCourses() {
        List<Course> courses = courseMapper.findAll();
        List<Map<String, Object>> courseList = new ArrayList<>();
        
        for (Course course : courses) {
            Map<String, Object> courseInfo = new HashMap<>();
            courseInfo.put("id", course.getId());
            courseInfo.put("name", course.getName());
            courseInfo.put("description", course.getDescription());
            courseInfo.put("status", course.getStatus());
            
            Teacher teacher = teacherMapper.findById(course.getTeacherId());
            if (teacher != null) {
                courseInfo.put("teacherName", teacher.getName());
            }
            courseList.add(courseInfo);
        }
        
        return courseList;
    }

    @GetMapping("/courses/pending")
    @RequiresRole({"admin"})
    public List<Map<String, Object>> getPendingCourses() {
        List<Course> courses = courseMapper.findAll();
        List<Map<String, Object>> courseList = new ArrayList<>();
        
        for (Course course : courses) {
            if ("pending".equals(course.getStatus()) || "draft".equals(course.getStatus())) {
                Map<String, Object> courseInfo = new HashMap<>();
                courseInfo.put("id", course.getId());
                courseInfo.put("name", course.getName());
                courseInfo.put("description", course.getDescription());
                courseInfo.put("status", course.getStatus());
                
                Teacher teacher = teacherMapper.findById(course.getTeacherId());
                if (teacher != null) {
                    courseInfo.put("teacherName", teacher.getName());
                }
                courseList.add(courseInfo);
            }
        }
        
        return courseList;
    }

    @PostMapping("/courses/{id}/approve")
    @RequiresRole({"admin"})
    public Map<String, Object> approveCourse(@PathVariable Long id) {
        Course course = courseMapper.findById(id);
        if (course == null) {
            Map<String, Object> response = new HashMap<>();
            response.put("message", "课程不存在");
            response.put("success", false);
            return response;
        }

        course.setStatus("published");
        courseMapper.update(course);

        // Notify enrolled students
        notifyStudentsCourseApproved(course);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "审核通过");
        response.put("success", true);
        return response;
    }

    @PostMapping("/courses/{id}/reject")
    @RequiresRole({"admin"})
    public Map<String, Object> rejectCourse(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String reason = body.get("reason");
        
        Course course = courseMapper.findById(id);
        if (course == null) {
            Map<String, Object> response = new HashMap<>();
            response.put("message", "课程不存在");
            response.put("success", false);
            return response;
        }

        course.setStatus("archived");
        courseMapper.update(course);

        // Notify teacher
        notifyTeacherCourseRejected(course, reason);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "已拒绝");
        response.put("success", true);
        return response;
    }

    private void notifyStudentsCourseApproved(Course course) {
        try {
            List<Enrollment> enrollments = enrollmentMapper.findByCourseId(course.getId());
            for (Enrollment enrollment : enrollments) {
                Student student = studentMapper.findById(enrollment.getStudentId());
                if (student != null && student.getUserId() != null) {
                    String username = userMapper.findUsernameById(student.getUserId());
                    if (username != null) {
                        webSocketService.notifyCourseApproved(username, course.getId(), course.getName());
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[AdminController] Failed to notify students: " + e.getMessage());
        }
    }

    private void notifyTeacherCourseRejected(Course course, String reason) {
        try {
            Teacher teacher = teacherMapper.findById(course.getTeacherId());
            if (teacher != null && teacher.getUserId() != null) {
                String username = userMapper.findUsernameById(teacher.getUserId());
                if (username != null) {
                    webSocketService.notifyCourseRejected(username, course.getId(), course.getName(), reason);
                }
            }
        } catch (Exception e) {
            System.err.println("[AdminController] Failed to notify teacher: " + e.getMessage());
        }
    }

    @GetMapping("/lectures/pending")
    @RequiresRole({"admin"})
    public List<Map<String, Object>> getPendingLectures() {
        List<Lecture> lectures = lectureMapper.findPending();
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (Lecture lecture : lectures) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", lecture.getId());
            item.put("title", lecture.getTitle());
            item.put("courseId", lecture.getCourseId());
            item.put("courseName", lecture.getCourseName());
            item.put("originalFilename", lecture.getOriginalFilename());
            item.put("type", lecture.getType());
            item.put("status", lecture.getStatus());
            item.put("createdAt", lecture.getCreatedAt());
            
            if (lecture.getCourseId() != null) {
                Course course = courseMapper.findById(lecture.getCourseId());
                if (course != null && course.getTeacherId() != null) {
                    Teacher teacher = teacherMapper.findById(course.getTeacherId());
                    if (teacher != null) {
                        item.put("teacherName", teacher.getName());
                    }
                }
            }
            
            result.add(item);
        }
        
        return result;
    }

    @PostMapping("/lectures/{id}/approve")
    @RequiresRole({"admin"})
    public Map<String, Object> approveLecture(@PathVariable Long id, @RequestAttribute("userId") Long userId) {
        Lecture lecture = lectureMapper.findById(id);
        if (lecture == null) {
            Map<String, Object> response = new HashMap<>();
            response.put("message", "讲义不存在");
            response.put("success", false);
            return response;
        }

        lectureMapper.approve(id, userId);

        String teacherUsername = null;
        if (lecture.getCourseId() != null) {
            Course course = courseMapper.findById(lecture.getCourseId());
            if (course != null && course.getTeacherId() != null) {
                Teacher teacher = teacherMapper.findById(course.getTeacherId());
                if (teacher != null && teacher.getUserId() != null) {
                    teacherUsername = userMapper.findUsernameById(teacher.getUserId());
                }
            }
        }

        if (teacherUsername != null) {
            webSocketService.notifyLectureApproved(teacherUsername, id, lecture.getTitle());
        }

        try {
            if (lecture != null) {
                Map<String, Object> doc = new HashMap<>();
                doc.put("id", lecture.getId());
                doc.put("name", lecture.getTitle() != null ? lecture.getTitle() : "");
                doc.put("title", lecture.getTitle() != null ? lecture.getTitle() : "");
                doc.put("content", lecture.getContent() != null ? lecture.getContent() : "");
                doc.put("description", lecture.getContent() != null ? lecture.getContent() : "");
                doc.put("type", lecture.getType() != null ? lecture.getType() : "");
                doc.put("courseId", lecture.getCourseId());
                doc.put("viewCount", lecture.getViewCount() != null ? lecture.getViewCount() : 0);
                doc.put("createdAt", lecture.getCreatedAt() != null ? lecture.getCreatedAt().toString() : "");
                doc.put("status", "approved");

                elasticsearchClient.index(i -> i
                    .index("lectures")
                    .id(String.valueOf(id))
                    .document(doc)
                );
                elasticsearchClient.indices().refresh(r -> r.index("lectures"));
            }
        } catch (Exception e) {
            System.out.println("[AdminController] Failed to index to ES: " + e.getMessage());
        }

        Map<String, Object> response = new HashMap<>();
        response.put("message", "审核通过");
        response.put("success", true);
        return response;
    }

    @PostMapping("/lectures/{id}/reject")
    @RequiresRole({"admin"})
    public Map<String, Object> rejectLecture(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String reason = body.get("reason");

        Lecture lecture = lectureMapper.findById(id);
        if (lecture == null) {
            Map<String, Object> response = new HashMap<>();
            response.put("message", "讲义不存在");
            response.put("success", false);
            return response;
        }

        lectureMapper.reject(id, reason);

        String teacherUsername = null;
        System.out.println("[rejectLecture] lecture.getCourseId(): " + lecture.getCourseId());
        if (lecture.getCourseId() != null) {
            Course course = courseMapper.findById(lecture.getCourseId());
            System.out.println("[rejectLecture] course: " + course + ", teacherId: " + (course != null ? course.getTeacherId() : "null"));
            if (course != null && course.getTeacherId() != null) {
                Teacher teacher = teacherMapper.findById(course.getTeacherId());
                System.out.println("[rejectLecture] teacher: " + teacher + ", teacher.userId: " + (teacher != null ? teacher.getUserId() : "null"));
                if (teacher != null && teacher.getUserId() != null) {
                    teacherUsername = userMapper.findUsernameById(teacher.getUserId());
                    System.out.println("[rejectLecture] teacherUsername: " + teacherUsername);
                }
            }
        }

        if (teacherUsername != null) {
            System.out.println("[rejectLecture] Sending notification to teacher: " + teacherUsername);
            webSocketService.notifyLectureRejected(teacherUsername, id, lecture.getTitle(), reason != null ? reason : "");
        } else {
            System.out.println("[rejectLecture] Cannot send notification: teacherUsername is null");
        }

        try {
            elasticsearchClient.delete(d -> d
                .index("lectures")
                .id(String.valueOf(id))
            );
            elasticsearchClient.indices().refresh(r -> r.index("lectures"));
        } catch (Exception e) {
            System.out.println("[AdminController] Failed to delete from ES: " + e.getMessage());
        }

        Map<String, Object> response = new HashMap<>();
        response.put("message", "已拒绝");
        response.put("success", true);
        return response;
    }

    @GetMapping("/stats")
    @RequiresRole({"admin"})
    public Map<String, Object> getStats() {
        List<User> users = userMapper.findAll();
        List<Course> courses = courseMapper.findAll();
        List<Student> students = studentMapper.findAll();
        List<Teacher> teachers = teacherMapper.findAll();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", users.size());
        stats.put("totalCourses", courses.size());
        stats.put("totalStudents", students.size());
        stats.put("totalTeachers", teachers.size());
        stats.put("totalActiveUsers", users.size());
        
        return stats;
    }

    @DeleteMapping("/users/{id}")
    @RequiresRole({"admin"})
    public Map<String, Object> deleteUser(@PathVariable Long id) {
        userMapper.deleteById(id);
        Map<String, Object> response = new HashMap<>();
        response.put("message", "删除成功");
        response.put("success", true);
        return response;
    }

    @PutMapping("/users/{id}")
    @RequiresRole({"admin"})
    public Map<String, Object> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> userData) {
        User user = userMapper.findById(id);
        if (user == null) {
            Map<String, Object> response = new HashMap<>();
            response.put("message", "用户不存在");
            response.put("success", false);
            return response;
        }

        if (userData.containsKey("name")) {
            String name = (String) userData.get("name");
            if ("student".equals(user.getRole())) {
                Student s = studentMapper.findByUserId(id);
                if (s != null) {
                    s.setName(name);
                    studentMapper.update(s);
                }
            } else if ("teacher".equals(user.getRole())) {
                Teacher t = teacherMapper.findByUserId(id);
                if (t != null) {
                    t.setName(name);
                    teacherMapper.update(t);
                }
            } else if ("admin".equals(user.getRole())) {
                Admin a = adminMapper.findByUserId(id);
                if (a != null) {
                    a.setName(name);
                    adminMapper.update(a);
                }
            }
        }

        if (userData.containsKey("role")) {
            user.setRole((String) userData.get("role"));
            userMapper.update(user);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("message", "更新成功");
        response.put("success", true);
        return response;
    }

    // ========== 批量导入用户 ==========

    @GetMapping("/users/template")
    @RequiresRole("admin")
    public ResponseEntity<byte[]> downloadUserTemplate() {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("用户导入模板");
            
            // 创建表头行
            Row headerRow = sheet.createRow(0);
            String[] headers = {"用户名", "姓名", "角色", "密码"};
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }
            
            // 添加示例数据
            String[][] examples = {
                {"student001", "张三", "学生", "<设置独立密码>"},
                {"student002", "李四", "学生", "<设置独立密码>"},
                {"teacher001", "王老师", "教师", "<设置独立密码>"},
                {"admin001", "系统管理员", "管理员", "<设置独立密码>"}
            };
            
            for (int i = 0; i < examples.length; i++) {
                Row row = sheet.createRow(i + 1);
                for (int j = 0; j < examples[i].length; j++) {
                    row.createCell(j).setCellValue(examples[i][j]);
                }
            }
            
            // 添加说明行
            int noteRow = examples.length + 2;
            String[] notes = {
                "说明：",
                "1. 第一行为表头，不要删除",
                "2. 角色只能是：学生、教师、管理员",
                "3. 用户名不能重复，重复将被跳过",
                "4. 密码不填则默认为<设置独立密码>",
                "5. 建议一次导入不超过2000条数据"
            };
            
            CellStyle noteStyle = workbook.createCellStyle();
            Font noteFont = workbook.createFont();
            noteFont.setColor(IndexedColors.RED.getIndex());
            noteStyle.setFont(noteFont);
            
            for (int i = 0; i < notes.length; i++) {
                Row row = sheet.createRow(noteRow + i);
                Cell cell = row.createCell(0);
                cell.setCellValue(notes[i]);
                cell.setCellStyle(noteStyle);
            }
            
            // 自动调整列宽
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }
            
            // 转换为字节数组
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            byte[] content = out.toByteArray();
            
            HttpHeaders httpHeaders = new HttpHeaders();
            httpHeaders.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            httpHeaders.setContentDispositionFormData("attachment", "user_import_template.xlsx");
            
            return ResponseEntity.ok()
                .headers(httpHeaders)
                .body(content);
                
        } catch (Exception e) {
            throw new RuntimeException("生成模板失败", e);
        }
    }

    @PostMapping("/users/import")
    @RequiresRole("admin")
    public Map<String, Object> importUsers(@RequestParam("file") MultipartFile file) {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> successList = new ArrayList<>();
        List<Map<String, Object>> failList = new ArrayList<>();
        int successCount = 0;
        int skipCount = 0;

        String filename = file.getOriginalFilename();
        boolean isExcel = filename != null && (filename.endsWith(".xlsx") || filename.endsWith(".xls"));

        try {
            if (isExcel) {
                // 解析Excel文件
                try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
                    Sheet sheet = workbook.getSheetAt(0);
                    
                    // 从第二行开始读取（跳过表头）
                    for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                        Row row = sheet.getRow(i);
                        if (row == null) continue;
                        
                        int lineNumber = i + 1;
                        
                        // 读取单元格数据
                        String username = getCellValue(row.getCell(0));
                        String name = getCellValue(row.getCell(1));
                        String role = getCellValue(row.getCell(2));
                        String password = getCellValue(row.getCell(3));
                        
                        // 如果用户名为空，跳过
                        if (username.isEmpty()) continue;
                        
                        // 导入文件必须提供初始密码
                        if (password.isEmpty()) {
                            throw new IllegalArgumentException("缺少初始密码");
                        }
                        
                        // 处理导入逻辑
                        ImportResult importResult = processUserImport(lineNumber, username, name, role, password);
                        
                        if (importResult.success) {
                            successList.add(importResult.data);
                            successCount++;
                        } else if (importResult.skipped) {
                            failList.add(importResult.data);
                            skipCount++;
                        } else {
                            failList.add(importResult.data);
                        }
                    }
                }
            } else {
                // 解析CSV/TXT文件（原有逻辑）
                BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
                String line;
                int lineNumber = 0;

                // 跳过第一行（表头）
                reader.readLine();

                while ((line = reader.readLine()) != null) {
                    lineNumber++;
                    line = line.trim();

                    // 跳过空行和注释行
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }

                    String[] parts = line.split(",");
                    if (parts.length < 3) {
                        Map<String, Object> failItem = new HashMap<>();
                        failItem.put("line", lineNumber);
                        failItem.put("data", line);
                        failItem.put("reason", "数据格式错误，至少需要用户名、姓名、角色");
                        failList.add(failItem);
                        continue;
                    }

                    String username = parts[0].trim();
                    String name = parts[1].trim();
                    String role = parts[2].trim();
                    String password = parts.length > 3 ? parts[3].trim() : "";
                    if (password.isEmpty()) throw new IllegalArgumentException("缺少初始密码");

                    ImportResult importResult = processUserImport(lineNumber, username, name, role, password);
                    
                    if (importResult.success) {
                        successList.add(importResult.data);
                        successCount++;
                    } else if (importResult.skipped) {
                        failList.add(importResult.data);
                        skipCount++;
                    } else {
                        failList.add(importResult.data);
                    }
                }

                reader.close();
            }

            result.put("success", true);
            result.put("message", "导入完成");
            result.put("successCount", successCount);
            result.put("skipCount", skipCount);
            result.put("failCount", failList.size());
            result.put("successList", successList);
            result.put("failList", failList);

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "导入失败：" + e.getMessage());
        }

        return result;
    }

    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                }
                return String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                return cell.getCellFormula();
            default:
                return "";
        }
    }

    private static class ImportResult {
        boolean success;
        boolean skipped;
        Map<String, Object> data;
        
        ImportResult(boolean success, boolean skipped, Map<String, Object> data) {
            this.success = success;
            this.skipped = skipped;
            this.data = data;
        }
    }

    private ImportResult processUserImport(int lineNumber, String username, String name, String role, String password) {
        // 验证数据
        if (username.isEmpty() || name.isEmpty() || role.isEmpty()) {
            Map<String, Object> failItem = new HashMap<>();
            failItem.put("line", lineNumber);
            failItem.put("data", username + "," + name + "," + role);
            failItem.put("reason", "用户名、姓名、角色不能为空");
            return new ImportResult(false, false, failItem);
        }

        // 转换角色
        String roleCode;
        switch (role) {
            case "学生":
                roleCode = "student";
                break;
            case "教师":
                roleCode = "teacher";
                break;
            case "管理员":
                roleCode = "admin";
                break;
            default:
                Map<String, Object> failItem = new HashMap<>();
                failItem.put("line", lineNumber);
                failItem.put("data", username + "," + name + "," + role);
                failItem.put("reason", "角色必须是：学生、教师、管理员");
                return new ImportResult(false, false, failItem);
        }

        // 检查用户名是否已存在
        if (userMapper.existsByUsername(username)) {
            Map<String, Object> failItem = new HashMap<>();
            failItem.put("line", lineNumber);
            failItem.put("data", username + "," + name + "," + role);
            failItem.put("reason", "用户名已存在");
            return new ImportResult(false, true, failItem);
        }

        try {
            // 创建用户
            User user = new User();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode(password));
            user.setRole(roleCode);
            user.setCreatedAt(LocalDateTime.now());
            userMapper.insert(user);

            // 创建角色详情
            LocalDateTime now = LocalDateTime.now();
            if ("student".equals(roleCode)) {
                Student student = new Student();
                student.setUserId(user.getId());
                student.setName(name);
                student.setAvatar(null);
                student.setLevel(1);
                student.setCreatedAt(now);
                studentMapper.insert(student);
            } else if ("teacher".equals(roleCode)) {
                Teacher teacher = new Teacher();
                teacher.setUserId(user.getId());
                teacher.setName(name);
                teacher.setAvatar(null);
                teacher.setLevel(1);
                teacher.setCreatedAt(now);
                teacherMapper.insert(teacher);
            } else if ("admin".equals(roleCode)) {
                Admin admin = new Admin();
                admin.setUserId(user.getId());
                admin.setName(name);
                admin.setAvatar(null);
                admin.setLevel(1);
                admin.setCreatedAt(now);
                adminMapper.insert(admin);
            }

            Map<String, Object> successItem = new HashMap<>();
            successItem.put("line", lineNumber);
            successItem.put("username", username);
            successItem.put("name", name);
            successItem.put("role", role);
            return new ImportResult(true, false, successItem);

        } catch (Exception e) {
            Map<String, Object> failItem = new HashMap<>();
            failItem.put("line", lineNumber);
            failItem.put("data", username + "," + name + "," + role);
            failItem.put("reason", "导入失败：" + e.getMessage());
            return new ImportResult(false, false, failItem);
        }
    }
}
