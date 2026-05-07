package com.scenic.service;
import com.scenic.entity.KnowledgeBase;
import java.util.List;

public interface KnowledgeBaseService {
    List<KnowledgeBase> listAll();
    void save(KnowledgeBase entity);
    void delete(Integer id);
    String getAllKnowledge();
}