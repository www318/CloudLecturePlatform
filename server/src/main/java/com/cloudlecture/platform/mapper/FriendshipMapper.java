package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Friendship;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface FriendshipMapper {
    List<Friendship> findByUserId(@Param("userId") Long userId);
    Friendship findByUserIdAndFriendId(@Param("userId") Long userId, @Param("friendId") Long friendId);
    int insert(Friendship friendship);
    int update(Friendship friendship);
    int delete(@Param("userId") Long userId, @Param("friendId") Long friendId);
}
