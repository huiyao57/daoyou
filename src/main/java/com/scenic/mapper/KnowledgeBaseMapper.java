// mapper/KnowledgeBaseMapper.xml.java
package com.scenic.mapper;

import com.scenic.entity.KnowledgeBase;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface KnowledgeBaseMapper {
    List<KnowledgeBase> listAll();
    void insert(KnowledgeBase knowledgeBase);
    void update(KnowledgeBase knowledgeBase);
    void deleteById(Integer id);
    // 用于给数字人加载知识库内容
    String getTotalKnowledge();
}