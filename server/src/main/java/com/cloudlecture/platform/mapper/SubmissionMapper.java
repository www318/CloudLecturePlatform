package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Submission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface SubmissionMapper {

    int insert(Submission submission);

    int update(Submission submission);

    int deleteById(Long id);

    Submission findById(Long id);

    List<Submission> findByStudentId(Long studentId);

    List<Submission> findByHomeworkId(Long homeworkId);

    Submission findByHomeworkIdAndStudentId(@Param("homeworkId") Long homeworkId, @Param("studentId") Long studentId);

    List<Submission> findByHomeworkIdWithGrades(Long homeworkId);

    List<Submission> findAll();

    int countByHomeworkId(Long homeworkId);

    int updateScoreAndComment(@Param("id") Long id, @Param("score") BigDecimal score, @Param("comment") String comment);
}
