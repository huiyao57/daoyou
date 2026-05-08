package com.scenic.controller;

import com.scenic.entity.InteractionLog;
import com.scenic.entity.KnowledgeBase;
import com.scenic.service.InteractionLogService;
import com.scenic.service.KnowledgeBaseService;
import com.scenic.util.DoubaoChatUtil;
import com.scenic.util.MilvusUtil;
import com.scenic.util.EmbeddingUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class ChatController {

    @Autowired
    private KnowledgeBaseService knowledgeBaseService;

    @Autowired
    private InteractionLogService interactionLogService;

    @Autowired
    private DoubaoChatUtil doubaoChatUtil;

    @PostMapping("/chat")
    public Map<String, String> chat(@RequestBody Map<String, String> param) {
        String question = param.get("question");
        if (question == null || question.trim().isEmpty()) {
            question = "用户没有输入问题";
        }

        try {
            List<Double> queryEmbedding = EmbeddingUtil.getEmbedding(question);
            
            List<MilvusUtil.VectorResult> results = MilvusUtil.search(queryEmbedding, 3);
            
            String context = results.stream()
                    .map(MilvusUtil.VectorResult::getText)
                    .collect(Collectors.joining("\n\n"));
            
            String prompt = "你是灵山胜境的数字导游，请基于以下知识回答用户问题：\n\n" +
                           context + "\n\n用户问题：" + question + "\n\n请简洁准确地回答。";
            
            String answer = doubaoChatUtil.chat(prompt);
            
            InteractionLog log = new InteractionLog();
            log.setUserQuestion(question);
            log.setAiAnswer(answer);
            log.setEmotionTag(analyzeEmotion(question));
            log.setCreateTime(LocalDateTime.now());
            interactionLogService.saveLog(log);
            
            Map<String, String> result = new HashMap<>();
            result.put("answer", answer);
            return result;
            
        } catch (Exception e) {
            e.printStackTrace();
            Map<String, String> result = new HashMap<>();
            result.put("answer", "抱歉，系统繁忙，请稍后再试。");
            return result;
        }
    }

    private String analyzeEmotion(String question) {
        if (question.contains("好") || question.contains("棒") || question.contains("美") 
            || question.contains("喜欢") || question.contains("精彩") || question.contains("满意")) {
            return "积极";
        } else if (question.contains("差") || question.contains("不好") || question.contains("失望")
            || question.contains("糟糕") || question.contains("不满意") || question.contains("慢")) {
            return "消极";
        }
        return "一般";
    }

    private String matchKnowledge(String q) {
        List<KnowledgeBase> list = knowledgeBaseService.listAll();
        for (KnowledgeBase kb : list) {
            String kbQuestion = kb.getTitle();
            if (kbQuestion != null && q.contains(kbQuestion)) {
                return kb.getContent();
            }
        }
        return null;
    }
}