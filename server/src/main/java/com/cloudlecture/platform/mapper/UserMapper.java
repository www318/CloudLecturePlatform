package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserMapper {

    User findByUsername(@Param("username") String username);

    User findById(@Param("id") Long id);

    List<User> findAll();

    int insert(User user);

    int deleteById(@Param("id") Long id);

    boolean existsByUsername(@Param("username") String username);

    List<User> findByRole(@Param("role") String role);

    String findUsernameById(@Param("id") Long id);

    Long findIdByUsername(@Param("username") String username);

    int update(User user);
}
