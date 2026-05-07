package com.scenic.service.impl;

import com.scenic.entity.InteractionLog;
import com.scenic.mapper.InteractionLogMapper;
import com.scenic.service.InteractionLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class InteractionLogServiceImpl implements InteractionLogService {

    @Autowired
    private InteractionLogMapper logMapper;

    @Override
    public void saveLog(InteractionLog log) {
        logMapper.insert(log);
    }

    @Override
    public int getTodayCount() {
        return logMapper.countToday();
    }

    @Override
    public List<Map<String, Object>> getHotQuestionTop5() {
        return logMapper.hotQuestionTop5();
    }

    @Override
    public List<Map<String, Object>> getEmotionCount() {
        return logMapper.countEmotion();
    }

    @Override
    public List<InteractionLog> getAllLog() {
        return logMapper.listAllLog();
    }

    @Override
    public Map<String, Object> buildReport() {
        Map<String, Object> report = new HashMap<>();
        report.put("总对话数", logMapper.listAllLog().size());
        report.put("今日对话", logMapper.countToday());
        return report;
    }
}