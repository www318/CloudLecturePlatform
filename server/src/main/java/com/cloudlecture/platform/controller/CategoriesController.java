package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.entity.Lecture;
import com.cloudlecture.platform.mapper.LectureMapper;
import com.cloudlecture.platform.security.RequiresRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/categories")
public class CategoriesController {

    @Autowired
    private LectureMapper lectureMapper;

    private final List<Map<String, Object>> categories = new ArrayList<>();

    public CategoriesController() {
        initCategories();
    }

    private void initCategories() {
        // 计算机科学
        Map<String, Object> cs = new HashMap<>();
        cs.put("id", 1);
        cs.put("label", "计算机科学");
        cs.put("sort", 1);
        cs.put("fileCount", 328);
        
        List<Map<String, Object>> csChildren = new ArrayList<>();
        
        Map<String, Object> undergraduate = new HashMap<>();
        undergraduate.put("id", 4);
        undergraduate.put("label", "本科");
        undergraduate.put("sort", 1);
        undergraduate.put("fileCount", 216);
        
        List<Map<String, Object>> ugChildren = new ArrayList<>();
        Map<String, Object> javaDev = new HashMap<>();
        javaDev.put("id", 9);
        javaDev.put("label", "Java开发");
        javaDev.put("sort", 1);
        javaDev.put("fileCount", 89);
        ugChildren.add(javaDev);
        
        Map<String, Object> frontend = new HashMap<>();
        frontend.put("id", 10);
        frontend.put("label", "前端框架");
        frontend.put("sort", 2);
        frontend.put("fileCount", 76);
        ugChildren.add(frontend);
        
        undergraduate.put("children", ugChildren);
        csChildren.add(undergraduate);
        
        Map<String, Object> graduate = new HashMap<>();
        graduate.put("id", 5);
        graduate.put("label", "研究生");
        graduate.put("sort", 2);
        graduate.put("fileCount", 112);
        csChildren.add(graduate);
        
        cs.put("children", csChildren);
        categories.add(cs);
        
        // 汉语言文学
        Map<String, Object> chinese = new HashMap<>();
        chinese.put("id", 2);
        chinese.put("label", "汉语言文学");
        chinese.put("sort", 2);
        chinese.put("fileCount", 186);
        
        List<Map<String, Object>> chineseChildren = new ArrayList<>();
        Map<String, Object> ancient = new HashMap<>();
        ancient.put("id", 6);
        ancient.put("label", "古代文学");
        ancient.put("sort", 1);
        ancient.put("fileCount", 95);
        chineseChildren.add(ancient);
        
        Map<String, Object> modern = new HashMap<>();
        modern.put("id", 7);
        modern.put("label", "现代文学");
        modern.put("sort", 2);
        modern.put("fileCount", 91);
        chineseChildren.add(modern);
        
        chinese.put("children", chineseChildren);
        categories.add(chinese);
        
        // 数学
        Map<String, Object> math = new HashMap<>();
        math.put("id", 3);
        math.put("label", "数学");
        math.put("sort", 3);
        math.put("fileCount", 156);
        
        List<Map<String, Object>> mathChildren = new ArrayList<>();
        Map<String, Object>高等数学 = new HashMap<>();
        高等数学.put("id", 8);
        高等数学.put("label", "高等数学");
        高等数学.put("sort", 1);
        高等数学.put("fileCount", 98);
        mathChildren.add(高等数学);
        math.put("children", mathChildren);
        categories.add(math);
    }

    @GetMapping
    @RequiresRole({"admin", "teacher", "student"})
    public List<Map<String, Object>> getCategories() {
        return categories;
    }

    @GetMapping("/{id}")
    @RequiresRole({"admin", "teacher", "student"})
    public Map<String, Object> getCategoryById(@PathVariable Long id) {
        return findCategory(categories, id);
    }

    private Map<String, Object> findCategory(List<Map<String, Object>> list, Long id) {
        for (Map<String, Object> cat : list) {
            if (cat.get("id").equals(id)) {
                return cat;
            }
            if (cat.get("children") != null) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> children = (List<Map<String, Object>>) cat.get("children");
                Map<String, Object> found = findCategory(children, id);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    @PostMapping
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> createCategory(@RequestBody Map<String, Object> request) {
        Long parentId = request.get("parentId") != null ? Long.parseLong(request.get("parentId").toString()) : null;
        String label = (String) request.get("label");
        Integer sort = request.get("sort") != null ? Integer.parseInt(request.get("sort").toString()) : 1;
        
        Map<String, Object> newCat = new HashMap<>();
        newCat.put("id", System.currentTimeMillis());
        newCat.put("label", label);
        newCat.put("sort", sort);
        newCat.put("fileCount", 0);
        newCat.put("children", new ArrayList<>());
        
        if (parentId == null) {
            categories.add(newCat);
        } else {
            Map<String, Object> parent = findCategory(categories, parentId);
            if (parent != null) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> children = (List<Map<String, Object>>) parent.get("children");
                children.add(newCat);
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("id", newCat.get("id"));
        result.put("message", "创建成功");
        return result;
    }

    @PutMapping("/{id}")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> updateCategory(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        Map<String, Object> cat = findCategory(categories, id);
        if (cat != null) {
            if (request.get("label") != null) {
                cat.put("label", request.get("label"));
            }
            if (request.get("sort") != null) {
                cat.put("sort", Integer.parseInt(request.get("sort").toString()));
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("message", "更新成功");
        return result;
    }

    @DeleteMapping("/{id}")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> deleteCategory(@PathVariable Long id) {
        deleteCategoryRecursive(categories, id);
        
        Map<String, Object> result = new HashMap<>();
        result.put("message", "删除成功");
        return result;
    }

    private boolean deleteCategoryRecursive(List<Map<String, Object>> list, Long id) {
        for (int i = 0; i < list.size(); i++) {
            Map<String, Object> cat = list.get(i);
            if (cat.get("id").equals(id)) {
                list.remove(i);
                return true;
            }
            if (cat.get("children") != null) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> children = (List<Map<String, Object>>) cat.get("children");
                if (deleteCategoryRecursive(children, id)) {
                    return true;
                }
            }
        }
        return false;
    }

    @PutMapping("/{id}/adjust")
    @RequiresRole("admin")
    public Map<String, Object> adjustCategory(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        List<Long> lectureIds = (List<Long>) request.get("lectureIds");
        String targetCategoryId = (String) request.get("targetCategoryId");
        
        if (lectureIds != null && targetCategoryId != null) {
            for (Long lectureId : lectureIds) {
                Lecture lecture = lectureMapper.findById(lectureId);
                if (lecture != null) {
                    lecture.setCategoryId(Long.parseLong(targetCategoryId));
                    lectureMapper.update(lecture);
                }
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("message", "批量调整成功");
        return result;
    }

    @GetMapping("/stats")
    @RequiresRole({"admin", "teacher"})
    public Map<String, Object> getCategoryStats() {
        Map<String, Object> stats = new HashMap<>();
        
        int totalLectures = 0;
        for (Map<String, Object> cat : categories) {
            int count = getFileCount(cat);
            totalLectures += count;
            stats.put("cat_" + cat.get("id"), count);
        }
        stats.put("total", totalLectures);
        
        List<Map<String, Object>> categoryList = new ArrayList<>();
        for (Map<String, Object> cat : categories) {
            Map<String, Object> stat = new HashMap<>();
            stat.put("id", cat.get("id"));
            stat.put("label", cat.get("label"));
            stat.put("count", getFileCount(cat));
            categoryList.add(stat);
        }
        stats.put("list", categoryList);
        
        Map<String, Object> result = new HashMap<>();
        result.put("data", stats);
        return result;
    }

    private int getFileCount(Map<String, Object> cat) {
        Object count = cat.get("fileCount");
        if (count instanceof Integer) {
            return (Integer) count;
        }
        return 0;
    }
}
