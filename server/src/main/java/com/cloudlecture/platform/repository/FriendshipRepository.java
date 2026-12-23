package com.cloudlecture.platform.repository;

import com.cloudlecture.platform.entity.Friendship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FriendshipRepository extends JpaRepository<Friendship, Long> {
    
    Optional<Friendship> findByUserIdAndFriendId(Long userId, Long friendId);
    
    List<Friendship> findByUserIdAndStatus(Long userId, String status);
    
    List<Friendship> findByFriendIdAndStatus(Long friendId, String status);
    
    @Query("SELECT f FROM Friendship f WHERE (f.userId = :userId OR f.friendId = :userId) AND f.status = 'accepted'")
    List<Friendship> findAcceptedFriendships(@Param("userId") Long userId);
    
    @Query("SELECT CASE WHEN COUNT(f) > 0 THEN true ELSE false END FROM Friendship f " +
           "WHERE ((f.userId = :userId1 AND f.friendId = :userId2) OR (f.userId = :userId2 AND f.friendId = :userId1)) " +
           "AND f.status = 'accepted'")
    boolean areFriends(@Param("userId1") Long userId1, @Param("userId2") Long userId2);
    
    @Query("SELECT f.friendId FROM Friendship f WHERE f.userId = :userId AND f.status = :status " +
           "UNION SELECT f.userId FROM Friendship f WHERE f.friendId = :userId AND f.status = :status")
    List<Long> findFriendIdsByUserIdAndStatus(@Param("userId") Long userId, @Param("status") String status);

    @Query("SELECT f FROM Friendship f WHERE ((f.userId = :userId1 AND f.friendId = :userId2) OR (f.userId = :userId2 AND f.friendId = :userId1))")
    Optional<Friendship> findFriendship(@Param("userId1") Long userId1, @Param("userId2") Long userId2);
}
