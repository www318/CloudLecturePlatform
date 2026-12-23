package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Follow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FollowMapper {
    int insertFollow(Follow follow);
    
    int deleteFollow(@Param("followerId") Long followerId, @Param("followingId") Long followingId);
    
    Follow findFollow(@Param("followerId") Long followerId, @Param("followingId") Long followingId);
    
    int countFollowing(@Param("userId") Long userId);
    
    int countFollowers(@Param("userId") Long userId);
    
    List<Long> findFollowingIds(@Param("userId") Long userId);
    
    List<Long> findFollowerIds(@Param("userId") Long userId);
    
    boolean isFollowing(@Param("followerId") Long followerId, @Param("followingId") Long followingId);
}
