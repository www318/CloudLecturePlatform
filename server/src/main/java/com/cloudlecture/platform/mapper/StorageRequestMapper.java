package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.StorageRequest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface StorageRequestMapper {
    StorageRequest findById(@Param("id") Long id);
    
    List<StorageRequest> findAll();
    
    List<StorageRequest> findByUserId(@Param("userId") Long userId);
    
    List<StorageRequest> findByStatus(@Param("status") String status);
    
    List<StorageRequest> findPendingRequests();
    
    int countByUserId(@Param("userId") Long userId);
    
    int countByStatus(@Param("status") String status);
    
    int updateStatus(@Param("id") Long id, @Param("status") String status);
    
    int insert(StorageRequest request);
    
    int update(StorageRequest request);
    
    int deleteById(@Param("id") Long id);
    
    int deleteByUserId(@Param("userId") Long userId);
}
