package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.dto.Result;
import com.cloudlecture.platform.entity.User;
import com.cloudlecture.platform.mapper.UserMapper;
import com.cloudlecture.platform.service.FollowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/follow")
public class FollowController {
    
    @Autowired
    private FollowService followService;
    
    @Autowired
    private UserMapper userMapper;
    
    @PostMapping("/{userId}")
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
    
    @DeleteMapping("/{userId}")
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
    
    @GetMapping("/status/{userId}")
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
    
    @GetMapping("/following/{userId}")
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

    @GetMapping("/followers/{userId}")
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
}
