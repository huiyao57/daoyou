package com.scenic.service.impl;

import com.scenic.entity.Message;
import com.scenic.mapper.MessageMapper;
import com.scenic.service.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class MessageServiceImpl implements MessageService {

    @Autowired
    private MessageMapper messageMapper;

    @Override
    public List<Message> getAll() {
        return messageMapper.findAll();
    }

    @Override
    public boolean add(Message message) {
        return messageMapper.add(message) > 0;
    }

    @Override
    public void delete(Integer id) {
        messageMapper.deleteById(id);
    }
}