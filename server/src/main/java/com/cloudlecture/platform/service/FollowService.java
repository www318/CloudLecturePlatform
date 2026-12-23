package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.Follow;
import com.cloudlecture.platform.mapper.FollowMapper;
import com.cloudlecture.platform.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class FollowService {
    
    @Autowired
    private FollowMapper followMapper;
    
    @Autowired
    private UserMapper userMapper;
    
    @Transactional
    public boolean follow(Long followerId, Long followingId) {
        if (followerId.equals(followingId)) {
            throw new RuntimeException("不能关注自己");
        }
        
        if (userMapper.findById(followingId) == null) {
            throw new RuntimeException("用户不存在");
        }
        
        Follow existing = followMapper.findFollow(followerId, followingId);
        if (existing != null) {
            throw new RuntimeException("已经关注了");
        }
        
        Follow follow = new Follow();
        follow.setFollowerId(followerId);
        follow.setFollowingId(followingId);
        follow.setCreatedAt(LocalDateTime.now());
        
        followMapper.insertFollow(follow);
        return true;
    }
    
    @Transactional
    public boolean unfollow(Long followerId, Long followingId) {
        int result = followMapper.deleteFollow(followerId, followingId);
        return result > 0;
    }
    
    public boolean isFollowing(Long followerId, Long followingId) {
        return followMapper.isFollowing(followerId, followingId);
    }
    
    public int getFollowingCount(Long userId) {
        return followMapper.countFollowing(userId);
    }
    
    public int getFollowerCount(Long userId) {
        return followMapper.countFollowers(userId);
    }
    
    public List<Long> getFollowingIds(Long userId) {
        return followMapper.findFollowingIds(userId);
    }
    
    public List<Long> getFollowerIds(Long userId) {
        return followMapper.findFollowerIds(userId);
    }
}
