package com.scenic.service.impl;

import com.scenic.entity.InteractionLog;
import com.scenic.mapper.InteractionLogMapper;
import com.scenic.service.InteractionLogService;
import com.scenic.util.SentimentAnalysisUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class InteractionLogServiceImpl implements InteractionLogService {

    @Autowired
    private InteractionLogMapper logMapper;

    @Autowired
    private SentimentAnalysisUtil sentimentAnalysisUtil;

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

        // 计算满意度
        long positiveCount = allLogs.stream()
                .filter(log -> "积极".equals(log.getEmotionTag()))
                .count();
        long negativeCount = allLogs.stream()
                .filter(log -> "消极".equals(log.getEmotionTag()))
                .count();
        double satisfactionRate = allLogs.isEmpty() ? 0 :
                (double) positiveCount / allLogs.size() * 100;
        report.put("满意度", String.format("%.2f%%", satisfactionRate));

        // 热门问题TOP5
        List<Map<String, Object>> hotQuestions = logMapper.hotQuestionTop5();
        report.put("热门问题TOP5", hotQuestions);

        // ===== 新增：情感关键词词云数据 =====
        Map<String, Integer> keywordFreq = new HashMap<>();
        List<String> negativeSamples = new ArrayList<>();
        List<String> positiveSamples = new ArrayList<>();

        for (InteractionLog log : allLogs) {
            String text = log.getUserQuestion() + " " + log.getAiAnswer();
            SentimentAnalysisUtil.SentimentResult result =
                    sentimentAnalysisUtil.analyzeByDictionary(text);

            // 统计关键词频次
            for (String kw : result.getKeywords()) {
                keywordFreq.put(kw, keywordFreq.getOrDefault(kw, 0) + 1);
            }

            // 收集典型样例
            if ("消极".equals(log.getEmotionTag()) && negativeSamples.size() < 5) {
                negativeSamples.add(log.getUserQuestion());
            }
            if ("积极".equals(log.getEmotionTag()) && positiveSamples.size() < 5) {
                positiveSamples.add(log.getUserQuestion());
            }
        }

        // 词云数据（按频次排序取前20）
        List<Map<String, Object>> wordCloud = keywordFreq.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(20)
                .map(e -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("word", e.getKey());
                    item.put("count", e.getValue());
                    return item;
                })
                .collect(Collectors.toList());
        report.put("情感关键词云", wordCloud);

        // ===== 新增：服务优化建议 =====
        List<String> suggestions = generateSuggestions(allLogs, negativeCount, hotQuestions);
        report.put("优化建议", suggestions);

        // 典型评价样例
        report.put("积极评价样例", positiveSamples);
        report.put("待改进问题样例", negativeSamples);

        return report;
    }

    /**
     * 根据数据分析生成服务优化建议
     */
    private List<String> generateSuggestions(List<InteractionLog> allLogs,
                                             long negativeCount,
                                             List<Map<String, Object>> hotQuestions) {
        List<String> suggestions = new ArrayList<>();
        int total = allLogs.size();

        // 建议1：满意度相关
        if (total > 0) {
            double negativeRate = (double) negativeCount / total;
            if (negativeRate > 0.15) {
                suggestions.add("游客负面反馈占比较高（" + String.format("%.1f%%", negativeRate * 100) +
                        "），建议排查数字人回答准确率，补充知识库内容。");
            } else if (negativeRate < 0.03) {
                suggestions.add("游客整体满意度优秀，可继续保持当前服务质量。");
            }
        }

        // 建议2：热门问题相关
        if (hotQuestions != null && !hotQuestions.isEmpty()) {
            String topQuestion = String.valueOf(hotQuestions.get(0).get("question"));
            suggestions.add("游客最关注的问题是「" + topQuestion +
                    "」，建议在景区入口或导览页显著位置增加相关提示。");
        }

        // 建议3：知识库优化
        suggestions.add("建议定期更新知识库，补充最新活动信息、票价变动、临时通知等时效性内容。");

        // 建议4：个性化推荐
        suggestions.add("可根据高频问题分类，优化数字人个性化推荐策略，主动为游客推送感兴趣的景点。");

        return suggestions;
    }

    @Override
    public List<Map<String, Object>> getSatisfactionTrend() {
        return logMapper.satisfactionTrend();
    }
}