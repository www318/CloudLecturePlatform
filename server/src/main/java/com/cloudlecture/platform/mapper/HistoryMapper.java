package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.History;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface HistoryMapper {
    History findById(@Param("id") Long id);
    List<History> findByUserId(@Param("userId") Long userId);
    List<History> findRecentByUserId(@Param("userId") Long userId, @Param("limit") Integer limit);
    int insert(History history);
    int deleteByUserId(@Param("userId") Long userId);
    int deleteById(@Param("id") Long id);
}
