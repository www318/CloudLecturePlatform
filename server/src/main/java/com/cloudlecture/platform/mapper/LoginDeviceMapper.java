package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.LoginDevice;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface LoginDeviceMapper {
    LoginDevice findById(@Param("id") Long id);
    
    List<LoginDevice> findByUserId(@Param("userId") Long userId);
    
    List<LoginDevice> findAll();
    
    LoginDevice findByUserIdAndDeviceToken(@Param("userId") Long userId, @Param("deviceToken") String deviceToken);
    
    int insert(LoginDevice device);
    
    int update(LoginDevice device);
    
    int updateLastActive(@Param("id") Long id);
    
    int setAllOffline(@Param("userId") Long userId);
    
    int setCurrentDevice(@Param("id") Long id, @Param("isCurrent") Boolean isCurrent);
    
    int deleteById(@Param("id") Long id);
    
    int deleteByUserId(@Param("userId") Long userId);
    
    int countByUserId(@Param("userId") Long userId);
}
