package com.scenic.service;

import com.scenic.entity.InteractionLog;
import java.util.List;
import java.util.Map;

public interface InteractionLogService {
    void saveLog(InteractionLog log);
    int getTodayCount();
    List<Map<String,Object>> getHotQuestionTop5();
    List<Map<String,Object>> getEmotionCount();
    List<InteractionLog> getAllLog();
    Map<String, Object> buildReport();
    int getWeekCount();
    List<Map<String,Object>> getSatisfactionTrend();
}