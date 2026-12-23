package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.LearningPlan;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface LearningPlanMapper {
    List<LearningPlan> findByUserId(@Param("userId") Long userId);
    LearningPlan findById(@Param("id") Long id);
    int insert(LearningPlan plan);
    int update(LearningPlan plan);
    int deleteById(@Param("id") Long id);
}
