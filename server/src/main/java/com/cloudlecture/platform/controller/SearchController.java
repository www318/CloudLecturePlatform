package com.cloudlecture.platform.controller;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.cloudlecture.platform.entity.Course;
import com.cloudlecture.platform.entity.Lecture;
import com.cloudlecture.platform.entity.Teacher;
import com.cloudlecture.platform.mapper.CourseMapper;
import com.cloudlecture.platform.mapper.LectureMapper;
import com.cloudlecture.platform.mapper.TeacherMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/search")
public class SearchController {

    @Autowired
    private LectureMapper lectureMapper;

    @Autowired
    private CourseMapper courseMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired(required = false)
    private ElasticsearchClient elasticsearchClient;

    private String highlightText(String text, String keyword) {
        if (text == null || keyword == null) return text;
        String lowerText = text.toLowerCase();
        String lowerKeyword = keyword.toLowerCase();
        int index = lowerText.indexOf(lowerKeyword);
        if (index >= 0) {
            return text.substring(0, index) + "<em>" + text.substring(index, index + keyword.length()) + "</em>" + text.substring(index + keyword.length());
        }
        return text;
    }

    @GetMapping("/lectures")
    public ResponseEntity<?> searchLectures(
            @RequestParam(required = false, defaultValue = "") String q,
            @RequestParam(required = false, defaultValue = "false") boolean searchInContent,
            @RequestParam(required = false, defaultValue = "false") boolean fuzzy,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer limit,
            @RequestParam(required = false) String sort) {
        
        System.out.println("[SearchController] Searching: q='" + q + "', searchInContent=" + searchInContent + ", fuzzy=" + fuzzy);
        
        List<Map<String, Object>> results = new ArrayList<>();
        String keyword = q.toLowerCase();
        
        try {
            if (elasticsearchClient != null) {
                BoolQuery.Builder boolQuery = new BoolQuery.Builder();
                
                Query searchQuery;
                if (keyword.isEmpty()) {
                    // When no keyword, match all documents
                    searchQuery = Query.of(qb -> qb.matchAll(m -> m));
                } else {
                    // When keyword provided, use multi-match
                    searchQuery = Query.of(qb -> qb
                        .multiMatch(mm -> mm
                            .query(keyword)
                            .fields("name^3", "title^2", "content", "description")
                            .type(fuzzy ? TextQueryType.BestFields : TextQueryType.BestFields)
                            .fuzziness(fuzzy ? "AUTO" : "0")
                        )
                    );
                }
                
                boolQuery.must(searchQuery);
                
                // Add filter for approved lectures only
                Query approvedFilter = Query.of(qb -> qb
                    .term(t -> t.field("status").value("approved"))
                );
                boolQuery.filter(approvedFilter);

                SearchRequest searchRequest = SearchRequest.of(s -> s
                    .index("lectures")
                    .query(Query.of(qq -> qq.bool(boolQuery.build())))
                    .highlight(h -> h
                        .fields("name", f -> f.preTags("<em>").postTags("</em>").numberOfFragments(0))
                        .fields("title", f -> f.preTags("<em>").postTags("</em>").numberOfFragments(0))
                        .fields("content", f -> f.preTags("<em>").postTags("</em>").fragmentSize(150).numberOfFragments(3))
                        .fields("description", f -> f.preTags("<em>").postTags("</em>").fragmentSize(150).numberOfFragments(3))
                    )
                    .from((page - 1) * limit)
                    .size(limit)
                );
                
                SearchResponse<Map> response = elasticsearchClient.search(searchRequest, Map.class);
                
                for (Hit<Map> hit : response.hits().hits()) {
                    Map<String, Object> source = hit.source();
                    if (source != null) {
                        Map<String, Object> result = new HashMap<>();
                        Long lectureId = ((Number) source.get("id")).longValue();
                        Lecture lecture = lectureMapper.findById(lectureId);

                        result.put("id", source.get("id"));
                        result.put("lectureId", source.get("id"));
                        result.put("name", source.get("name"));
                        result.put("title", source.get("title"));
                        result.put("content", source.get("content"));
                        result.put("description", source.get("description"));
                        result.put("type", source.get("type"));
                        result.put("courseId", source.get("courseId"));
                        result.put("viewCount", source.get("viewCount"));

                        if (lecture != null && lecture.getVideos() != null && !lecture.getVideos().isEmpty()) {
                            result.put("videos", lecture.getVideos());
                        } else {
                            result.put("videos", new java.util.ArrayList<>());
                        }

                        if (source.get("courseId") != null) {
                            Long courseId = ((Number) source.get("courseId")).longValue();
                            Course course = courseMapper.findById(courseId);
                            if (course != null && course.getTeacherId() != null) {
                                Teacher teacher = teacherMapper.findById(course.getTeacherId());
                                if (teacher != null) {
                                    result.put("teacherName", teacher.getName());
                                    result.put("teacherAvatar", teacher.getAvatar());
                                }
                            }
                        }

                        Map<String, Object> highlight = new HashMap<>();
                        if (hit.highlight() != null) {
                            hit.highlight().forEach((field, fragments) -> {
                                highlight.put(field, fragments);
                            });
                        }
                        result.put("highlight", highlight);
                        results.add(result);
                    }
                }
                System.out.println("[SearchController] ES returned " + results.size() + " results");
            } else {
                throw new Exception("Using database search");
            }
        } catch (Exception e) {
            System.out.println("[SearchController] Using database search: " + e.getMessage());
            // Only return approved lectures for students
            List<Lecture> lectures = lectureMapper.findByStatus("approved");

            for (Lecture lecture : lectures) {
                boolean matches = false;
                String title = lecture.getTitle();
                String content = lecture.getContent();

                if (title != null) {
                    if (fuzzy) {
                        matches = title.toLowerCase().contains(keyword);
                    } else {
                        matches = title.equalsIgnoreCase(q);
                    }
                }

                if (content != null && content.toLowerCase().contains(keyword)) {
                    matches = true;
                }

                if (matches) {
                    Map<String, Object> result = new HashMap<>();
                    result.put("id", lecture.getId());
                    result.put("lectureId", lecture.getId());
                    result.put("name", lecture.getTitle());
                    result.put("title", lecture.getTitle());
                    result.put("content", content);
                    result.put("description", content != null && content.length() > 100
                            ? content.substring(0, 100) + "..."
                            : content);
                    result.put("type", lecture.getType());
                    result.put("courseId", lecture.getCourseId());
                    result.put("viewCount", lecture.getViewCount());

                    if (lecture.getCourseId() != null) {
                        Course course = courseMapper.findById(lecture.getCourseId());
                        if (course != null && course.getTeacherId() != null) {
                            Teacher teacher = teacherMapper.findById(course.getTeacherId());
                            if (teacher != null) {
                                result.put("teacherName", teacher.getName());
                                result.put("teacherAvatar", teacher.getAvatar());
                            }
                        }
                    }

                    Map<String, Object> highlight = new HashMap<>();
                    if (title != null && title.toLowerCase().contains(keyword)) {
                        String highlightedTitle = highlightText(title, keyword);
                        highlight.put("name", Arrays.asList(highlightedTitle));
                        highlight.put("title", Arrays.asList(highlightedTitle));
                    }
                    if (content != null && content.toLowerCase().contains(keyword)) {
                        String highlightedContent = highlightText(content, keyword);
                        highlight.put("content", Arrays.asList(highlightedContent));
                        highlight.put("description", Arrays.asList(highlightedContent));
                    }
                    result.put("highlight", highlight);
                    results.add(result);
                }
            }
        }
        
        return ResponseEntity.ok(Map.of(
            "list", results,
            "total", results.size(),
            "page", page,
            "limit", limit
        ));
    }

    @GetMapping("/lectures/course/{courseId}")
    public ResponseEntity<?> searchLecturesByCourse(
            @PathVariable Long courseId,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer limit) {
        
        List<Map<String, Object>> results = new ArrayList<>();
        
        try {
            if (elasticsearchClient != null) {
                BoolQuery.Builder boolQuery = new BoolQuery.Builder();
                boolQuery.must(Query.of(q -> q
                    .term(t -> t.field("courseId").value(courseId))
                ));
                
                SearchRequest searchRequest = SearchRequest.of(s -> s
                    .index("lectures")
                    .query(Query.of(qq -> qq.bool(boolQuery.build())))
                    .from((page - 1) * limit)
                    .size(limit)
                );
                
                SearchResponse<Map> response = elasticsearchClient.search(searchRequest, Map.class);
                
                for (Hit<Map> hit : response.hits().hits()) {
                    Map<String, Object> source = hit.source();
                    if (source != null) {
                        Map<String, Object> result = new HashMap<>();
                        result.put("id", source.get("id"));
                        result.put("lectureId", source.get("id"));
                        result.put("name", source.get("name"));
                        result.put("title", source.get("title"));
                        result.put("content", source.get("content"));
                        result.put("description", source.get("content"));
                        result.put("type", source.get("type"));
                        result.put("courseId", source.get("courseId"));
                        result.put("viewCount", source.get("viewCount"));
                        result.put("highlight", Collections.emptyMap());
                        results.add(result);
                    }
                }
            } else {
                List<Lecture> lectures = lectureMapper.findAll();
                for (Lecture lecture : lectures) {
                    if (lecture.getCourseId() != null && lecture.getCourseId().equals(courseId)) {
                        Map<String, Object> result = new HashMap<>();
                        result.put("id", lecture.getId());
                        result.put("lectureId", lecture.getId());
                        result.put("name", lecture.getTitle());
                        result.put("title", lecture.getTitle());
                        result.put("content", lecture.getContent());
                        result.put("description", lecture.getContent());
                        result.put("type", lecture.getType());
                        result.put("courseId", lecture.getCourseId());
                        result.put("viewCount", lecture.getViewCount());
                        result.put("highlight", Collections.emptyMap());
                        results.add(result);
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("[SearchController] Error: " + e.getMessage());
            List<Lecture> lectures = lectureMapper.findAll();
            for (Lecture lecture : lectures) {
                if (lecture.getCourseId() != null && lecture.getCourseId().equals(courseId)) {
                    Map<String, Object> result = new HashMap<>();
                    result.put("id", lecture.getId());
                    result.put("lectureId", lecture.getId());
                    result.put("name", lecture.getTitle());
                    result.put("title", lecture.getTitle());
                    result.put("content", lecture.getContent());
                    result.put("description", lecture.getContent());
                    result.put("type", lecture.getType());
                    result.put("courseId", lecture.getCourseId());
                    result.put("viewCount", lecture.getViewCount());
                    result.put("highlight", Collections.emptyMap());
                    results.add(result);
                }
            }
        }
        
        return ResponseEntity.ok(Map.of(
            "list", results,
            "total", results.size(),
            "page", page,
            "limit", limit
        ));
    }

    @PostMapping("/lectures/index")
    public ResponseEntity<?> indexAllLectures() {
        try {
            if (elasticsearchClient == null) {
                return ResponseEntity.ok(Map.of("message", "ES not available"));
            }
            
            List<Lecture> lectures = lectureMapper.findAll();
            int indexed = 0;
            
            for (Lecture lecture : lectures) {
                try {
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
                    doc.put("status", lecture.getStatus() != null ? lecture.getStatus() : "pending");
                    
                    elasticsearchClient.index(i -> i
                        .index("lectures")
                        .id(String.valueOf(lecture.getId()))
                        .document(doc)
                    );
                    indexed++;
                    System.out.println("[SearchController] Indexed lecture " + lecture.getId() + ": " + lecture.getTitle());
                } catch (Exception e) {
                    System.out.println("[SearchController] Error indexing lecture " + lecture.getId() + ": " + e.getMessage());
                }
            }
            
            elasticsearchClient.indices().refresh(r -> r.index("lectures"));
            
            return ResponseEntity.ok(Map.of("message", "Indexed " + indexed + " lectures", "indexed", indexed));
        } catch (Exception e) {
            System.out.println("[SearchController] Index error: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.ok(Map.of("message", "Index failed: " + e.getMessage()));
        }
    }

    @PostMapping("/lectures/index/{lectureId}")
    public ResponseEntity<?> indexLecture(@PathVariable Long lectureId) {
        try {
            if (elasticsearchClient == null) {
                return ResponseEntity.ok(Map.of("message", "ES not available"));
            }
            
            Lecture lecture = lectureMapper.findById(lectureId);
            if (lecture == null) {
                return ResponseEntity.ok(Map.of("message", "Lecture not found"));
            }
            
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
            doc.put("status", lecture.getStatus() != null ? lecture.getStatus() : "pending");
            
            System.out.println("[SearchController] Indexing lecture " + lectureId + ": " + doc);
            
            elasticsearchClient.index(i -> i
                .index("lectures")
                .id(String.valueOf(lectureId))
                .document(doc)
            );
            
            elasticsearchClient.indices().refresh(r -> r.index("lectures"));
            
            return ResponseEntity.ok(Map.of("message", "Lecture indexed"));
        } catch (Exception e) {
            System.out.println("[SearchController] Index error: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.ok(Map.of("message", "Index failed: " + e.getMessage()));
        }
    }

    @DeleteMapping("/lectures/index")
    public ResponseEntity<?> clearIndex() {
        try {
            if (elasticsearchClient == null) {
                return ResponseEntity.ok(Map.of("message", "ES not available"));
            }
            elasticsearchClient.indices().delete(d -> d.index("lectures"));
            return ResponseEntity.ok(Map.of("message", "Index cleared"));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("message", "Clear failed: " + e.getMessage()));
        }
    }
}
