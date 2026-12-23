package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.ForumPost;
import com.cloudlecture.platform.entity.ForumComment;
import com.cloudlecture.platform.entity.User;
import com.cloudlecture.platform.entity.Student;
import com.cloudlecture.platform.entity.Teacher;
import com.cloudlecture.platform.mapper.ForumMapper;
import com.cloudlecture.platform.mapper.UserMapper;
import com.cloudlecture.platform.mapper.StudentMapper;
import com.cloudlecture.platform.mapper.TeacherMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ForumService {

    @Autowired
    private ForumMapper forumMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private WebSocketService webSocketService;

    // ============ Post operations ============

    @Transactional
    public ForumPost createPost(ForumPost post) {
        post.setViewCount(0);
        post.setLikeCount(0);
        post.setReplyCount(0);
        post.setStatus("pending");
        post.setIsTop(0);
        post.setIsEssence(0);
        post.setCreatedAt(LocalDateTime.now());
        post.setUpdatedAt(LocalDateTime.now());
        forumMapper.insertPost(post);
        return post;
    }

    public ForumPost getPostById(Long id, Long currentUserId, String role) {
        ForumPost post = forumMapper.findPostById(id);
        if (post == null) {
            return null;
        }
        
        boolean isOwner = currentUserId != null && post.getUserId().equals(currentUserId);
        boolean isAdmin = "admin".equals(role);
        
        if ("approved".equals(post.getStatus())) {
            forumMapper.incrementViewCount(id);
            return post;
        } else if (isOwner || isAdmin) {
            if ("approved".equals(post.getStatus())) {
                forumMapper.incrementViewCount(id);
            }
            return post;
        }
        
        return null;
    }
    
    public ForumPost getPostById(Long id) {
        return getPostById(id, null, null);
    }

    public List<ForumPost> getAllPosts() {
        return forumMapper.findAllPosts();
    }

    public List<ForumPost> getPostsByCategory(String category) {
        return forumMapper.findPostsByCategory(category);
    }

    public List<ForumPost> getPostsByUserId(Long userId) {
        return forumMapper.findPostsByUserId(userId);
    }

    public List<ForumPost> getTopPosts() {
        return forumMapper.findTopPosts();
    }

    @Transactional
    public ForumPost updatePost(Long id, ForumPost post, Long userId) {
        ForumPost existing = forumMapper.findPostById(id);
        if (existing == null) {
            throw new RuntimeException("帖子不存在");
        }
        if (!existing.getUserId().equals(userId)) {
            throw new RuntimeException("没有权限修改此帖子");
        }
        post.setId(id);
        forumMapper.updatePost(post);
        return forumMapper.findPostById(id);
    }

    @Transactional
    public void deletePost(Long id, Long userId, String role) {
        ForumPost existing = forumMapper.findPostById(id);
        if (existing == null) {
            throw new RuntimeException("帖子不存在");
        }
        if (!existing.getUserId().equals(userId) && !"admin".equals(role)) {
            throw new RuntimeException("没有权限删除此帖子");
        }
        forumMapper.deletePost(id);
    }

    @Transactional
    public ForumPost togglePostTop(Long id, Long userId, String role) {
        if (!"admin".equals(role)) {
            throw new RuntimeException("只有管理员可以置顶帖子");
        }
        ForumPost post = forumMapper.findPostById(id);
        if (post == null) {
            throw new RuntimeException("帖子不存在");
        }
        int newTop = post.getIsTop() == 1 ? 0 : 1;
        forumMapper.updatePostTop(id, newTop);
        return forumMapper.findPostById(id);
    }

    @Transactional
    public ForumPost togglePostEssence(Long id, Long userId, String role) {
        if (!"admin".equals(role)) {
            throw new RuntimeException("只有管理员可以加精帖子");
        }
        ForumPost post = forumMapper.findPostById(id);
        if (post == null) {
            throw new RuntimeException("帖子不存在");
        }
        int newEssence = post.getIsEssence() == 1 ? 0 : 1;
        forumMapper.updatePostEssence(id, newEssence);
        return forumMapper.findPostById(id);
    }

    // ============ Admin moderation ============
    
    public List<ForumPost> getPendingPosts() {
        return forumMapper.findPendingPosts();
    }
    
    public List<ForumPost> getAllPostsForAdmin() {
        return forumMapper.findAllPostsForAdmin();
    }
    
    @Transactional
    public ForumPost approvePost(Long id, Long reviewerId) {
        ForumPost post = forumMapper.findPostById(id);
        if (post == null) {
            throw new RuntimeException("帖子不存在");
        }
        if (!"pending".equals(post.getStatus())) {
            throw new RuntimeException("帖子状态不是待审核");
        }
        forumMapper.updatePostStatus(id, "approved", reviewerId, null);
        notifyPostAuthor(id, "approved");
        return forumMapper.findPostById(id);
    }
    
    @Transactional
    public ForumPost rejectPost(Long id, Long reviewerId, String reason) {
        ForumPost post = forumMapper.findPostById(id);
        if (post == null) {
            throw new RuntimeException("帖子不存在");
        }
        if (!"pending".equals(post.getStatus())) {
            throw new RuntimeException("帖子状态不是待审核");
        }
        forumMapper.updatePostStatus(id, "rejected", reviewerId, reason);
        notifyPostAuthor(id, "rejected", reason);
        return forumMapper.findPostById(id);
    }

    public void notifyPostAuthor(Long postId, String status) {
        notifyPostAuthor(postId, status, null);
    }

    public void notifyPostAuthor(Long postId, String status, String reason) {
        try {
            ForumPost post = forumMapper.findPostById(postId);
            if (post == null) return;

            String username = userMapper.findUsernameById(post.getUserId());
            if (username == null) return;

            if ("approved".equals(status)) {
                webSocketService.notifyPostApproved(username, post.getId(), post.getTitle());
            } else if ("rejected".equals(status)) {
                webSocketService.notifyPostRejected(username, post.getId(), post.getTitle(), reason);
            }
        } catch (Exception e) {
            System.out.println("[ForumService] Failed to notify post author: " + e.getMessage());
        }
    }

    // ============ Comment operations ============

    @Transactional
    public ForumComment createComment(ForumComment comment) {
        comment.setLikeCount(0);
        comment.setStatus("published");
        comment.setCreatedAt(LocalDateTime.now());
        comment.setUpdatedAt(LocalDateTime.now());
        forumMapper.insertComment(comment);
        forumMapper.incrementReplyCount(comment.getPostId());
        return comment;
    }

    public ForumComment getCommentById(Long id) {
        return forumMapper.findCommentById(id);
    }

    public List<ForumComment> getCommentsByPostId(Long postId) {
        return forumMapper.findCommentsByPostId(postId);
    }

    public List<ForumComment> getCommentsByUserId(Long userId) {
        return forumMapper.findCommentsByUserId(userId);
    }

    @Transactional
    public ForumComment updateComment(Long id, ForumComment comment, Long userId) {
        ForumComment existing = forumMapper.findCommentById(id);
        if (existing == null) {
            throw new RuntimeException("评论不存在");
        }
        if (!existing.getUserId().equals(userId)) {
            throw new RuntimeException("没有权限修改此评论");
        }
        comment.setId(id);
        forumMapper.updateComment(comment);
        return forumMapper.findCommentById(id);
    }

    @Transactional
    public void deleteComment(Long id, Long userId, String role) {
        ForumComment existing = forumMapper.findCommentById(id);
        if (existing == null) {
            throw new RuntimeException("评论不存在");
        }
        if (!existing.getUserId().equals(userId) && !"admin".equals(role)) {
            throw new RuntimeException("没有权限删除此评论");
        }
        forumMapper.deleteComment(id);
        forumMapper.decrementReplyCount(existing.getPostId());
    }

    // ============ Like operations ============

    @Transactional
    public Map<String, Object> togglePostLike(Long postId, Long userId) {
        int existing = forumMapper.findLikeByUserAndTarget(userId, postId, "post");
        Map<String, Object> result = new HashMap<>();
        
        if (existing > 0) {
            forumMapper.deleteLike(userId, postId, "post");
            forumMapper.decrementLikeCount(postId);
            result.put("liked", false);
        } else {
            forumMapper.insertLike(userId, postId, "post");
            forumMapper.incrementLikeCount(postId);
            result.put("liked", true);
        }
        
        ForumPost post = forumMapper.findPostById(postId);
        result.put("likeCount", post.getLikeCount());
        return result;
    }

    @Transactional
    public Map<String, Object> toggleCommentLike(Long commentId, Long userId) {
        int existing = forumMapper.findLikeByUserAndTarget(userId, commentId, "comment");
        Map<String, Object> result = new HashMap<>();
        
        if (existing > 0) {
            forumMapper.deleteLike(userId, commentId, "comment");
            forumMapper.decrementCommentLikeCount(commentId);
            result.put("liked", false);
        } else {
            forumMapper.insertLike(userId, commentId, "comment");
            forumMapper.incrementCommentLikeCount(commentId);
            result.put("liked", true);
        }
        
        ForumComment comment = forumMapper.findCommentById(commentId);
        result.put("likeCount", comment.getLikeCount());
        return result;
    }

    public boolean hasUserLikedPost(Long postId, Long userId) {
        return forumMapper.findLikeByUserAndTarget(userId, postId, "post") > 0;
    }

    public boolean hasUserLikedComment(Long commentId, Long userId) {
        return forumMapper.findLikeByUserAndTarget(userId, commentId, "comment") > 0;
    }

    public Map<String, Object> getPostLikeStatus(Long postId, Long userId) {
        Map<String, Object> result = new HashMap<>();
        result.put("liked", hasUserLikedPost(postId, userId));
        ForumPost post = forumMapper.findPostById(postId);
        result.put("likeCount", post != null ? post.getLikeCount() : 0);
        return result;
    }

    public Map<String, Object> getCommentLikeStatus(Long commentId, Long userId) {
        Map<String, Object> result = new HashMap<>();
        result.put("liked", hasUserLikedComment(commentId, userId));
        ForumComment comment = forumMapper.findCommentById(commentId);
        result.put("likeCount", comment != null ? comment.getLikeCount() : 0);
        return result;
    }

    // ============ Search operations ============

    public List<ForumPost> searchPosts(String keyword) {
        return forumMapper.searchPosts(keyword);
    }

    public List<ForumPost> getHotPosts(int limit) {
        return forumMapper.findHotPosts(limit);
    }

    public List<ForumPost> getLatestPosts(int limit) {
        return forumMapper.findLatestPosts(limit);
    }

    // ============ User operations ============

    public Map<String, Object> getUserProfile(Long userId) {
        User user = userMapper.findById(userId);
        List<ForumPost> posts = forumMapper.findPostsByUserId(userId);
        List<ForumComment> comments = forumMapper.findCommentsByUserId(userId);
        
        String displayName = user != null ? user.getUsername() : "未知用户";
        if (user != null) {
            if ("student".equals(user.getRole())) {
                Student student = studentMapper.findByUserId(userId);
                if (student != null && student.getName() != null && !student.getName().isEmpty()) {
                    displayName = student.getName();
                }
            } else if ("teacher".equals(user.getRole())) {
                Teacher teacher = teacherMapper.findByUserId(userId);
                if (teacher != null && teacher.getName() != null && !teacher.getName().isEmpty()) {
                    displayName = teacher.getName();
                }
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("userId", userId);
        result.put("username", user != null ? user.getUsername() : "未知用户");
        result.put("displayName", displayName);
        result.put("role", user != null ? user.getRole() : "student");
        result.put("gender", user != null ? user.getGender() : null);
        result.put("createdAt", user != null && user.getCreatedAt() != null 
            ? user.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) 
            : "");
        result.put("postCount", posts.size());
        result.put("commentCount", comments.size());
        result.put("posts", posts);
        result.put("recentComments", comments.stream().limit(10).toList());
        
        // Calculate total likes
        int totalLikes = posts.stream().mapToInt(p -> p.getLikeCount() != null ? p.getLikeCount() : 0).sum();
        result.put("totalLikes", totalLikes);
        
        return result;
    }

    // ============ Report operations ============

    @Transactional
    public void reportPost(Long postId, Long userId, String reason) {
        ForumPost post = forumMapper.findPostById(postId);
        if (post == null) {
            throw new RuntimeException("帖子不存在");
        }
        forumMapper.insertReport(postId, userId, "post", reason);
    }

    @Transactional
    public void reportComment(Long commentId, Long userId, String reason) {
        ForumComment comment = forumMapper.findCommentById(commentId);
        if (comment == null) {
            throw new RuntimeException("评论不存在");
        }
        forumMapper.insertReport(commentId, userId, "comment", reason);
    }

    // ============ Statistics ============

    public Map<String, Object> getForumStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalPosts", forumMapper.countPosts());
        stats.put("totalComments", forumMapper.countComments());
        stats.put("totalUsers", forumMapper.countActiveUsers());
        return stats;
    }
}
