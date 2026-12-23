package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.ForumPost;
import com.cloudlecture.platform.entity.ForumComment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ForumMapper {

    // ============ Post operations ============
    int insertPost(ForumPost post);

    int updatePost(ForumPost post);

    int deletePost(Long id);

    ForumPost findPostById(Long id);

    List<ForumPost> findAllPosts();

    List<ForumPost> findPostsByCategory(@Param("category") String category);

    List<ForumPost> findPostsByUserId(@Param("userId") Long userId);

    List<ForumPost> findTopPosts();

    int incrementViewCount(Long id);

    int incrementLikeCount(Long id);

    int decrementLikeCount(Long id);

    int incrementReplyCount(Long id);

    int decrementReplyCount(Long id);

    int updatePostStatus(@Param("id") Long id, @Param("status") String status, @Param("reviewerId") Long reviewerId, @Param("rejectReason") String rejectReason);

    int updatePostTop(@Param("id") Long id, @Param("isTop") Integer isTop);

    int updatePostEssence(@Param("id") Long id, @Param("isEssence") Integer isEssence);

    // Admin moderation
    List<ForumPost> findPendingPosts();

    List<ForumPost> findAllPostsForAdmin();

    // ============ Comment operations ============
    int insertComment(ForumComment comment);

    int updateComment(ForumComment comment);

    int deleteComment(Long id);

    ForumComment findCommentById(Long id);

    List<ForumComment> findCommentsByPostId(@Param("postId") Long postId);

    List<ForumComment> findCommentsByUserId(@Param("userId") Long userId);

    int incrementCommentLikeCount(Long id);

    int decrementCommentLikeCount(Long id);

    int updateCommentStatus(@Param("id") Long id, @Param("status") String status);

    // ============ Like operations ============
    int insertLike(@Param("userId") Long userId, @Param("targetId") Long targetId, @Param("targetType") String targetType);

    int deleteLike(@Param("userId") Long userId, @Param("targetId") Long targetId, @Param("targetType") String targetType);

    int findLikeByUserAndTarget(@Param("userId") Long userId, @Param("targetId") Long targetId, @Param("targetType") String targetType);

    int countPostLikes(@Param("postId") Long postId);

    int countCommentLikes(@Param("commentId") Long commentId);

    // ============ Search operations ============
    List<ForumPost> searchPosts(@Param("keyword") String keyword);

    List<ForumPost> findHotPosts(@Param("limit") int limit);

    List<ForumPost> findLatestPosts(@Param("limit") int limit);

    // ============ Report operations ============
    int insertReport(@Param("targetId") Long targetId, @Param("userId") Long userId, @Param("targetType") String targetType, @Param("reason") String reason);

    // ============ Statistics ============
    int countPosts();

    int countComments();

    int countActiveUsers();
}
