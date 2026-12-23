package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Admin;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AdminMapper {

    Admin findByUserId(@Param("userId") Long userId);

    Admin findById(@Param("id") Long id);

    List<Admin> findAll();

    int insert(Admin admin);

    int update(Admin admin);

    int deleteById(@Param("id") Long id);
}
