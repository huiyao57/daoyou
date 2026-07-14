package com.scenic.service;

import com.scenic.entity.Message;
import java.util.List;

public interface MessageService {
    List<Message> getAll();
    boolean add(Message message);
    void delete(Integer id);
}