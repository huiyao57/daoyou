package com.scenic.controller;

import com.scenic.entity.InteractionLog;
import com.scenic.entity.KnowledgeBase;
import com.scenic.service.DigitalHumanService;
import com.scenic.service.InteractionLogService;
import com.scenic.service.KnowledgeBaseService;
import com.scenic.util.DoubaoChatUtil;
import com.scenic.util.MilvusUtil;
import com.scenic.util.DoubaoEmbeddingUtil;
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
            // 1. 将用户问题转为向量
            List<Double> queryEmbedding = DoubaoEmbeddingUtil.getEmbedding(question);
            
            // 2. 从 Milvus 检索最相关的 3 段知识
            List<MilvusUtil.VectorResult> results = MilvusUtil.search(queryEmbedding, 3);
            
            // 3. 构建上下文
            String context = results.stream()
                    .map(MilvusUtil.VectorResult::getText)
                    .collect(Collectors.joining("\n\n"));
            
            // 4. 构建 Prompt
            String prompt = "你是灵山胜境的数字导游，请基于以下知识回答用户问题：\n\n" +
                           context + "\n\n用户问题：" + question + "\n\n请简洁准确地回答。";
            
            // 5. 调用 AI
            String answer = doubaoChatUtil.chat(prompt);
            
            // 6. 记录日志
            InteractionLog log = new InteractionLog();
            log.setUserQuestion(question);
            log.setAiAnswer(answer);
            log.setEmotionTag("一般");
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