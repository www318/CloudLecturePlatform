package com.cloudlecture.platform.controller;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.cloudlecture.platform.dto.ForumPostSearchResult;
import com.cloudlecture.platform.dto.Result;
import com.cloudlecture.platform.entity.ForumPost;
import com.cloudlecture.platform.entity.ForumComment;
import com.cloudlecture.platform.entity.User;
import com.cloudlecture.platform.mapper.ForumMapper;
import com.cloudlecture.platform.mapper.UserMapper;
import com.cloudlecture.platform.security.RequiresRole;
import com.cloudlecture.platform.service.FollowService;
import com.cloudlecture.platform.service.ForumService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.*;

@RestController
@RequestMapping("/forum")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class ForumController {

    @Autowired
    private ForumService forumService;

    @Autowired
    private ForumMapper forumMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired(required = false)
    private ElasticsearchClient elasticsearchClient;

    private static final String FORUM_INDEX = "forum_posts";

    // ============ Post endpoints ============

    @GetMapping("/posts")
    public Result<List<ForumPost>> getAllPosts() {
        return Result.success(forumService.getAllPosts());
    }

    @GetMapping("/posts/category/{category}")
    public Result<List<ForumPost>> getPostsByCategory(@PathVariable String category) {
        return Result.success(forumService.getPostsByCategory(category));
    }

    @GetMapping("/posts/user/{userId}")
    public Result<List<ForumPost>> getPostsByUserId(@PathVariable Long userId) {
        return Result.success(forumService.getPostsByUserId(userId));
    }

    @GetMapping("/posts/top")
    public Result<List<ForumPost>> getTopPosts() {
        return Result.success(forumService.getTopPosts());
    }

    @GetMapping("/posts/{id}")
    public Result<ForumPost> getPostById(@PathVariable Long id, @RequestAttribute(value = "userId", required = false) Long userId, @RequestAttribute(value = "role", required = false) String role) {
        ForumPost post = forumService.getPostById(id, userId, role);
        if (post == null) {
            return Result.error(404, "帖子不存在或无权访问");
        }
        return Result.success(post);
    }

    @PostMapping("/posts")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<ForumPost> createPost(@RequestBody ForumPost post, @RequestAttribute("userId") Long userId) {
        post.setUserId(userId);
        ForumPost created = forumService.createPost(post);
        
        return Result.success(created);
    }

    @PostMapping("/posts/convert")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<String> convertFileToMarkdown(@RequestParam("file") MultipartFile file) {
        try {
            String filename = file.getOriginalFilename();
            String content;
            
            if (filename != null && filename.toLowerCase().endsWith(".docx")) {
                content = "[Word文件: " + filename + "]\n\n请在前端使用mammoth.js转换或直接粘贴内容。";
            } else if (filename != null && filename.toLowerCase().endsWith(".pdf")) {
                try (PDDocument document = PDDocument.load(file.getBytes())) {
                    PDFTextStripper stripper = new PDFTextStripper();
                    stripper.setSortByPosition(true);
                    String text = stripper.getText(document);
                    
                    // Convert to simple markdown format
                    content = convertTextToMarkdown(text);
                    content = "# " + filename + "\n\n" + content;
                }
            } else if (filename != null && filename.toLowerCase().endsWith(".txt")) {
                String text = new String(file.getBytes(), StandardCharsets.UTF_8);
                content = convertTextToMarkdown(text);
            } else {
                return Result.error("不支持的文件类型，仅支持 .docx, .pdf, .txt");
            }
            
            return Result.success(content);
        } catch (Exception e) {
            System.out.println("[ForumController] File conversion error: " + e.getMessage());
            e.printStackTrace();
            return Result.error("文件处理失败: " + e.getMessage());
        }
    }
    
    private String convertTextToMarkdown(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        
        StringBuilder md = new StringBuilder();
        String[] lines = text.split("\n");
        
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) {
                md.append("\n");
                continue;
            }
            
            // Check if line is a numbered list item
            if (line.matches("^\\d+\\..*")) {
                md.append(line).append("\n");
            }
            // Check if line is a bullet point
            else if (line.matches("^[•\\-\\*]\\s+.*")) {
                md.append(line).append("\n");
            }
            // Check if line looks like a heading (all caps or short line)
            else if (line.length() < 80 && line.equals(line.toUpperCase()) && !line.matches(".*[a-z].*")) {
                md.append("## ").append(line).append("\n");
            }
            // Regular paragraph
            else {
                md.append(line).append("\n\n");
            }
        }
        
        return md.toString();
    }

    @PutMapping("/posts/{id}")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<ForumPost> updatePost(@PathVariable Long id, @RequestBody ForumPost post, @RequestAttribute("userId") Long userId) {
        ForumPost updated = forumService.updatePost(id, post, userId);
        
        // Update in Elasticsearch
        indexPostToElasticsearch(updated);
        
        return Result.success(updated);
    }

    @DeleteMapping("/posts/{id}")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Void> deletePost(@PathVariable Long id, @RequestAttribute("userId") Long userId, @RequestAttribute("role") String role) {
        forumService.deletePost(id, userId, role);
        
        // Delete from Elasticsearch
        deletePostFromElasticsearch(id);
        
        return Result.success();
    }

    @PutMapping("/posts/{id}/top")
    @RequiresRole("admin")
    public Result<ForumPost> togglePostTop(@PathVariable Long id, @RequestAttribute("userId") Long userId, @RequestAttribute("role") String role) {
        ForumPost post = forumService.togglePostTop(id, userId, role);
        
        // Update in Elasticsearch
        indexPostToElasticsearch(post);
        
        return Result.success(post);
    }

    @PutMapping("/posts/{id}/essence")
    @RequiresRole("admin")
    public Result<ForumPost> togglePostEssence(@PathVariable Long id, @RequestAttribute("userId") Long userId, @RequestAttribute("role") String role) {
        ForumPost post = forumService.togglePostEssence(id, userId, role);
        
        // Update in Elasticsearch
        indexPostToElasticsearch(post);
        
        return Result.success(post);
    }

    // ============ Admin moderation endpoints ============
    
    @GetMapping("/admin/pending-posts")
    @RequiresRole("admin")
    public Result<List<ForumPost>> getPendingPosts() {
        return Result.success(forumService.getPendingPosts());
    }

    @GetMapping("/admin/all-posts")
    @RequiresRole("admin")
    public Result<List<ForumPost>> getAllPostsForAdmin() {
        return Result.success(forumService.getAllPostsForAdmin());
    }

    @PostMapping("/admin/posts/{id}/approve")
    @RequiresRole("admin")
    public Result<ForumPost> approvePost(@PathVariable Long id, @RequestAttribute("userId") Long reviewerId) {
        ForumPost post = forumService.approvePost(id, reviewerId);
        
        // Index to Elasticsearch if approved
        if ("approved".equals(post.getStatus())) {
            indexPostToElasticsearch(post);
        }
        
        return Result.success(post);
    }

    @PostMapping("/admin/posts/{id}/reject")
    @RequiresRole("admin")
    public Result<ForumPost> rejectPost(@PathVariable Long id, @RequestBody Map<String, String> request, @RequestAttribute("userId") Long reviewerId) {
        String reason = request.get("reason");
        ForumPost post = forumService.rejectPost(id, reviewerId, reason);
        
        return Result.success(post);
    }

    @GetMapping("/posts/{id}/like")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Map<String, Object>> getPostLikeStatus(@PathVariable Long id, @RequestAttribute("userId") Long userId) {
        return Result.success(forumService.getPostLikeStatus(id, userId));
    }

    @PostMapping("/posts/{id}/like")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Map<String, Object>> togglePostLike(@PathVariable Long id, @RequestAttribute("userId") Long userId) {
        return Result.success(forumService.togglePostLike(id, userId));
    }

    // ============ Comment endpoints ============

    @GetMapping("/comments/post/{postId}")
    public Result<List<ForumComment>> getCommentsByPostId(@PathVariable Long postId) {
        return Result.success(forumService.getCommentsByPostId(postId));
    }

    @GetMapping("/comments/user/{userId}")
    public Result<List<ForumComment>> getCommentsByUserId(@PathVariable Long userId) {
        return Result.success(forumService.getCommentsByUserId(userId));
    }

    @GetMapping("/comments/{id}")
    public Result<ForumComment> getCommentById(@PathVariable Long id) {
        return Result.success(forumService.getCommentById(id));
    }

    @PostMapping("/comments")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<ForumComment> createComment(@RequestBody ForumComment comment, @RequestAttribute("userId") Long userId) {
        comment.setUserId(userId);
        return Result.success(forumService.createComment(comment));
    }

    @PutMapping("/comments/{id}")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<ForumComment> updateComment(@PathVariable Long id, @RequestBody ForumComment comment, @RequestAttribute("userId") Long userId) {
        return Result.success(forumService.updateComment(id, comment, userId));
    }

    @DeleteMapping("/comments/{id}")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Void> deleteComment(@PathVariable Long id, @RequestAttribute("userId") Long userId, @RequestAttribute("role") String role) {
        forumService.deleteComment(id, userId, role);
        return Result.success();
    }

    @GetMapping("/comments/{id}/like")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Map<String, Object>> getCommentLikeStatus(@PathVariable Long id, @RequestAttribute("userId") Long userId) {
        return Result.success(forumService.getCommentLikeStatus(id, userId));
    }

    @PostMapping("/comments/{id}/like")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Map<String, Object>> toggleCommentLike(@PathVariable Long id, @RequestAttribute("userId") Long userId) {
        return Result.success(forumService.toggleCommentLike(id, userId));
    }

    // ============ Search endpoints (Elasticsearch) ============

    @GetMapping("/search")
    public Result<List<ForumPostSearchResult>> searchPosts(@RequestParam String keyword) {
        return Result.success(searchPostsFromElasticsearch(keyword));
    }

    @GetMapping("/posts/hot")
    public Result<List<ForumPost>> getHotPosts(@RequestParam(defaultValue = "10") int limit) {
        return Result.success(forumService.getHotPosts(limit));
    }

    @GetMapping("/posts/latest")
    public Result<List<ForumPost>> getLatestPosts(@RequestParam(defaultValue = "10") int limit) {
        return Result.success(forumService.getLatestPosts(limit));
    }

    // ============ Elasticsearch endpoints ============

    @PostMapping("/admin/index/posts")
    @RequiresRole("admin")
    public Result<String> indexAllPosts() {
        try {
            List<ForumPost> posts = forumService.getAllPosts();
            int indexed = 0;
            
            for (ForumPost post : posts) {
                try {
                    indexPostToElasticsearch(post);
                    indexed++;
                } catch (Exception e) {
                    System.out.println("[ForumController] Error indexing post " + post.getId() + ": " + e.getMessage());
                }
            }
            
            if (elasticsearchClient != null) {
                elasticsearchClient.indices().refresh(r -> r.index(FORUM_INDEX));
            }
            
            return Result.success("Indexed " + indexed + " posts");
        } catch (Exception e) {
            System.out.println("[ForumController] Index error: " + e.getMessage());
            return Result.error("Index failed: " + e.getMessage());
        }
    }

    @DeleteMapping("/admin/index/posts")
    @RequiresRole("admin")
    public Result<String> clearIndex() {
        try {
            if (elasticsearchClient != null) {
                elasticsearchClient.indices().delete(d -> d.index(FORUM_INDEX));
            }
            return Result.success("Index cleared");
        } catch (Exception e) {
            return Result.error("Clear failed: " + e.getMessage());
        }
    }

    // ============ User endpoints ============

    @GetMapping("/user/{userId}/profile")
    public Result<Map<String, Object>> getUserProfile(@PathVariable Long userId) {
        return Result.success(forumService.getUserProfile(userId));
    }

    // ============ Report endpoints ============

    @PostMapping("/posts/{id}/report")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Void> reportPost(@PathVariable Long id, @RequestBody Map<String, String> data, @RequestAttribute("userId") Long userId) {
        forumService.reportPost(id, userId, data.get("reason"));
        return Result.success();
    }

    @PostMapping("/comments/{id}/report")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Void> reportComment(@PathVariable Long id, @RequestBody Map<String, String> data, @RequestAttribute("userId") Long userId) {
        forumService.reportComment(id, userId, data.get("reason"));
        return Result.success();
    }

    // ============ Follow endpoints ============
    
    @Autowired
    private FollowService followService;
    
    @PostMapping("/follow/{userId}")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Map<String, Object>> follow(
            @PathVariable Long userId,
            @RequestAttribute("userId") Long currentUserId) {
        
        try {
            followService.follow(currentUserId, userId);
            Map<String, Object> result = new HashMap<>();
            result.put("following", true);
            result.put("followingCount", followService.getFollowingCount(currentUserId));
            result.put("followerCount", followService.getFollowerCount(userId));
            return Result.success(result);
        } catch (RuntimeException e) {
            return Result.error(400, e.getMessage());
        }
    }
    
    @DeleteMapping("/follow/{userId}")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Map<String, Object>> unfollow(
            @PathVariable Long userId,
            @RequestAttribute("userId") Long currentUserId) {
        
        followService.unfollow(currentUserId, userId);
        Map<String, Object> result = new HashMap<>();
        result.put("following", false);
        result.put("followingCount", followService.getFollowingCount(currentUserId));
        result.put("followerCount", followService.getFollowerCount(userId));
        return Result.success(result);
    }
    
    @GetMapping("/follow/status/{userId}")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<Map<String, Object>> getFollowStatus(
            @PathVariable Long userId,
            @RequestAttribute("userId") Long currentUserId) {
        
        Map<String, Object> result = new HashMap<>();
        result.put("following", followService.isFollowing(currentUserId, userId));
        result.put("follower", followService.isFollowing(userId, currentUserId));
        result.put("followingCount", followService.getFollowingCount(userId));
        result.put("followerCount", followService.getFollowerCount(userId));
        return Result.success(result);
    }
    
    @GetMapping("/follow/following/{userId}")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<List<Map<String, Object>>> getFollowingList(@PathVariable Long userId) {
        List<Long> ids = followService.getFollowingIds(userId);
        List<Map<String, Object>> users = new ArrayList<>();
        for (Long id : ids) {
            User user = userMapper.findById(id);
            if (user != null) {
                Map<String, Object> userMap = new HashMap<>();
                userMap.put("id", user.getId());
                userMap.put("name", user.getUsername());
                userMap.put("role", user.getRole());
                users.add(userMap);
            }
        }
        return Result.success(users);
    }
    
    @GetMapping("/follow/followers/{userId}")
    @RequiresRole({"admin", "teacher", "student"})
    public Result<List<Map<String, Object>>> getFollowerList(@PathVariable Long userId) {
        List<Long> ids = followService.getFollowerIds(userId);
        List<Map<String, Object>> users = new ArrayList<>();
        for (Long id : ids) {
            User user = userMapper.findById(id);
            if (user != null) {
                Map<String, Object> userMap = new HashMap<>();
                userMap.put("id", user.getId());
                userMap.put("name", user.getUsername());
                userMap.put("role", user.getRole());
                users.add(userMap);
            }
        }
        return Result.success(users);
    }

    // ============ Stats endpoints ============

    @GetMapping("/stats")
    public Result<Map<String, Object>> getForumStats() {
        return Result.success(forumService.getForumStats());
    }

    // ============ Elasticsearch helper methods ============

    private void indexPostToElasticsearch(ForumPost post) {
        if (elasticsearchClient == null) {
            return;
        }
        
        try {
            Map<String, Object> doc = new HashMap<>();
            doc.put("id", post.getId());
            doc.put("userId", post.getUserId());
            doc.put("title", post.getTitle() != null ? post.getTitle() : "");
            doc.put("content", post.getContent() != null ? post.getContent() : "");
            doc.put("category", post.getCategory() != null ? post.getCategory() : "general");
            doc.put("tags", post.getTags() != null ? post.getTags() : "");
            doc.put("viewCount", post.getViewCount() != null ? post.getViewCount() : 0);
            doc.put("likeCount", post.getLikeCount() != null ? post.getLikeCount() : 0);
            doc.put("replyCount", post.getReplyCount() != null ? post.getReplyCount() : 0);
            doc.put("status", post.getStatus() != null ? post.getStatus() : "published");
            doc.put("createdAt", post.getCreatedAt() != null ? post.getCreatedAt().toString() : "");

            elasticsearchClient.index(i -> i
                .index(FORUM_INDEX)
                .id(String.valueOf(post.getId()))
                .document(doc)
            );
            
            System.out.println("[ForumController] Indexed post " + post.getId() + ": " + post.getTitle());
        } catch (Exception e) {
            System.out.println("[ForumController] Error indexing post: " + e.getMessage());
        }
    }

    private void deletePostFromElasticsearch(Long postId) {
        if (elasticsearchClient == null) {
            return;
        }
        
        try {
            elasticsearchClient.delete(d -> d
                .index(FORUM_INDEX)
                .id(String.valueOf(postId))
            );
            System.out.println("[ForumController] Deleted post from ES: " + postId);
        } catch (Exception e) {
            System.out.println("[ForumController] Error deleting post from ES: " + e.getMessage());
        }
    }

    private List<ForumPostSearchResult> searchPostsFromElasticsearch(String keyword) {
        if (elasticsearchClient == null || keyword == null || keyword.trim().isEmpty()) {
            List<ForumPost> posts = forumService.searchPosts(keyword);
            return convertToSearchResults(posts, null);
        }
        
        try {
            String searchKeyword = keyword.toLowerCase().trim();
            
            BoolQuery.Builder boolQuery = new BoolQuery.Builder();
            
            boolQuery.should(Query.of(q -> q
                .match(m -> m.field("title").query(searchKeyword).boost(3.0f))
            ));
            
            boolQuery.should(Query.of(q -> q
                .match(m -> m.field("content").query(searchKeyword).boost(1.0f))
            ));
            
            boolQuery.should(Query.of(q -> q
                .match(m -> m.field("tags").query(searchKeyword).boost(2.0f))
            ));
            
            Query statusFilter = Query.of(q -> q
                .term(t -> t.field("status").value("published"))
            );
            boolQuery.filter(statusFilter);

            SearchRequest searchRequest = SearchRequest.of(s -> s
                .index(FORUM_INDEX)
                .query(Query.of(q -> q.bool(boolQuery.build())))
                .highlight(h -> h
                    .fields("title", f -> f.preTags("<em>").postTags("</em>").numberOfFragments(0))
                    .fields("content", f -> f.preTags("<em>").postTags("</em>").fragmentSize(150).numberOfFragments(3))
                )
                .size(50)
            );

            SearchResponse<Map> response = elasticsearchClient.search(searchRequest, Map.class);
            
            List<ForumPostSearchResult> results = new ArrayList<>();
            Set<Long> addedIds = new HashSet<>();
            
            for (Hit<Map> hit : response.hits().hits()) {
                Map<String, Object> source = hit.source();
                if (source != null && source.get("id") != null) {
                    Long postId = ((Number) source.get("id")).longValue();
                    
                    if (addedIds.contains(postId)) {
                        continue;
                    }
                    addedIds.add(postId);
                    
                    ForumPost post = forumMapper.findPostById(postId);
                    if (post != null) {
                        Map<String, Object> highlight = new HashMap<>();
                        if (hit.highlight() != null) {
                            hit.highlight().forEach((field, fragments) -> {
                                highlight.put(field, fragments);
                            });
                        }
                        
                        ForumPostSearchResult result = convertToSearchResult(post, highlight);
                        results.add(result);
                    }
                }
            }
            
            System.out.println("[ForumController] ES search for '" + keyword + "' returned " + results.size() + " results");
            return results;
            
        } catch (Exception e) {
            System.out.println("[ForumController] ES search error, falling back to database: " + e.getMessage());
            List<ForumPost> posts = forumService.searchPosts(keyword);
            return convertToSearchResults(posts, null);
        }
    }
    
    private ForumPostSearchResult convertToSearchResult(ForumPost post, Map<String, Object> highlight) {
        ForumPostSearchResult result = new ForumPostSearchResult();
        result.setId(post.getId());
        result.setUserId(post.getUserId());
        result.setTitle(post.getTitle());
        result.setContent(post.getContent());
        result.setCategory(post.getCategory());
        result.setTags(post.getTags());
        result.setViewCount(post.getViewCount());
        result.setLikeCount(post.getLikeCount());
        result.setReplyCount(post.getReplyCount());
        result.setStatus(post.getStatus());
        result.setIsTop(post.getIsTop());
        result.setIsEssence(post.getIsEssence());
        result.setCreatedAt(post.getCreatedAt() != null ? post.getCreatedAt().toString() : null);
        result.setUpdatedAt(post.getUpdatedAt() != null ? post.getUpdatedAt().toString() : null);
        result.setUsername(post.getUsername());
        result.setUserAvatar(post.getUserAvatar());
        result.setUserRole(post.getUserRole());
        result.setHighlight(highlight);
        return result;
    }
    
    private List<ForumPostSearchResult> convertToSearchResults(List<ForumPost> posts, Map<String, Object> highlight) {
        return posts.stream()
            .map(post -> convertToSearchResult(post, highlight))
            .toList();
    }
}
