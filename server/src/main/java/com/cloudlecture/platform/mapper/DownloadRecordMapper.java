package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.DownloadRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface DownloadRecordMapper {
    List<DownloadRecord> findByUserId(@Param("userId") Long userId, @Param("limit") Integer limit);
    int insert(DownloadRecord record);
}
