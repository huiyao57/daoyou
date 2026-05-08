package com.scenic.service.impl;

import com.scenic.entity.InteractionLog;
import com.scenic.mapper.InteractionLogMapper;
import com.scenic.service.InteractionLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
    public int getWeekCount() {
        return logMapper.countWeek();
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
        List<InteractionLog> allLogs = logMapper.listAllLog();
        
        report.put("总对话数", allLogs.size());
        report.put("今日对话", logMapper.countToday());
        report.put("本周对话", logMapper.countWeek());
        
        List<Map<String, Object>> emotionData = logMapper.countEmotion();
        report.put("情感分布", emotionData);
        
        long positiveCount = allLogs.stream()
                .filter(log -> "积极".equals(log.getEmotionTag()))
                .count();
        double satisfactionRate = allLogs.isEmpty() ? 0 : 
                (double) positiveCount / allLogs.size() * 100;
        report.put("满意度", String.format("%.2f%%", satisfactionRate));
        
        List<Map<String, Object>> hotQuestions = logMapper.hotQuestionTop5();
        report.put("热门问题TOP5", hotQuestions);
        
        return report;
    }

    @Override
    public List<Map<String, Object>> getSatisfactionTrend() {
        return logMapper.satisfactionTrend();
    }
}