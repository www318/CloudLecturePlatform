package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.FriendRequest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface FriendRequestMapper {
    FriendRequest findById(@Param("id") Long id);
    List<FriendRequest> findPendingByToUserId(@Param("userId") Long userId);
    List<FriendRequest> findPendingByFromUserId(@Param("userId") Long userId);
    FriendRequest findExistingRequest(@Param("fromUserId") Long fromUserId, @Param("toUserId") Long toUserId);
    int insert(FriendRequest request);
    int updateStatus(@Param("id") Long id, @Param("status") String status);
}
