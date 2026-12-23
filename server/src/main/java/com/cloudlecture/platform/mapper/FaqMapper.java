package com.cloudlecture.platform.mapper;

import com.cloudlecture.platform.entity.Faq;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

@Mapper
public interface FaqMapper {

    int insert(Faq faq);

    int update(Faq faq);

    int deleteById(Long id);

    Faq findById(Long id);

    List<Faq> findAll();

    List<Faq> findByCategory(String category);

    List<Faq> searchByKeyword(String keyword);

    List<Faq> findHotFaqs(int limit);

    int incrementViewCount(Long id);

    int incrementUsefulCount(Long id);

    int incrementNotUsefulCount(Long id);

    List<Map<String, Object>> getCategories();
}
