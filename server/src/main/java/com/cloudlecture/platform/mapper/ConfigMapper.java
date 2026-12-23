package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Config;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface ConfigMapper {
    Config findById(@Param("id") Long id);
    Config findByKey(@Param("key") String key);
    List<Config> findAll();
    List<Config> findByCategory(@Param("category") String category);
    int insert(Config config);
    int update(Config config);
    int deleteById(@Param("id") Long id);
    int savePermissionConfig(@Param("module") String module, @Param("config") String config);
}
