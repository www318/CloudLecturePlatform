package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.AdminPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Mapper
@Repository
public interface AdminPermissionMapper {

    AdminPermission findById(@Param("id") Long id);

    List<AdminPermission> findByAdminId(@Param("adminId") Long adminId);

    List<AdminPermission> findByAdminIdAndResourceType(@Param("adminId") Long adminId, @Param("resourceType") String resourceType);

    int insert(AdminPermission adminPermission);

    int update(AdminPermission adminPermission);

    int deleteById(@Param("id") Long id);

    int deleteByAdminId(@Param("adminId") Long adminId);

    int deleteByAdminIdAndResourceType(@Param("adminId") Long adminId, @Param("resourceType") String resourceType);
}
