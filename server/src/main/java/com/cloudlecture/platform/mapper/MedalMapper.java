package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Medal;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface MedalMapper {
    Medal findById(@Param("id") Long id);
    
    List<Medal> findByUserId(@Param("userId") Long userId);
    
    List<Medal> findByUserIdAndType(@Param("userId") Long userId, @Param("type") String type);
    
    List<Medal> findAll();
    
    List<Medal> findByType(@Param("type") String type);
    
    int insert(Medal medal);
    
    int update(Medal medal);
    
    int deleteById(@Param("id") Long id);
    
    int deleteByUserId(@Param("userId") Long userId);
    
    int countByUserId(@Param("userId") Long userId);
    
    int countByUserIdAndType(@Param("userId") Long userId, @Param("type") String type);
}
