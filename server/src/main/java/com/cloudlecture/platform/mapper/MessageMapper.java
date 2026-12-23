package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Message;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface MessageMapper {
    Message findById(@Param("id") Long id);
    List<Message> findByUserId(@Param("userId") Long userId);
    List<Message> findByUserIdWithLimit(@Param("userId") Long userId, @Param("limit") Integer limit);
    int countUnread(@Param("userId") Long userId);
    int countUnreadByUserId(@Param("userId") Long userId);
    int insert(Message message);
    int markAsRead(@Param("id") Long id);
    int markAllAsRead(@Param("userId") Long userId);
    int deleteById(@Param("id") Long id);
}
