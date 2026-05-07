package com.scenic.service.impl;
import com.scenic.entity.KnowledgeBase;
import com.scenic.mapper.KnowledgeBaseMapper;
import com.scenic.service.KnowledgeBaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class KnowledgeBaseServiceImpl implements KnowledgeBaseService {
    @Autowired
    private KnowledgeBaseMapper mapper;

    @Override
    public List<KnowledgeBase> listAll() {
        return mapper.listAll();
    }

    @Override
    public void save(KnowledgeBase entity) {
        if(entity.getId()==null){
            mapper.insert(entity);
        }else{
            mapper.update(entity);
        }
    }

    @Override
    public void delete(Integer id) {
        mapper.deleteById(id);
    }

    @Override
    public String getAllKnowledge() {
        return mapper.getTotalKnowledge();
    }
}