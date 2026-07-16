package com.scenic.controller;

import com.scenic.entity.DigitalHumanConfig;
import com.scenic.entity.InteractionLog;
import com.scenic.service.DigitalHumanService;
import com.scenic.service.InteractionLogService;
import com.scenic.util.DoubaoChatUtil;
import com.scenic.util.EmbeddingUtil;
import com.scenic.util.MilvusUtil;
import com.scenic.util.SentimentAnalysisUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

@Controller
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    @Autowired
    private InteractionLogService interactionLogService;

    @Autowired
    private DoubaoChatUtil doubaoChatUtil;

    @Autowired
    private DigitalHumanService digitalHumanService;

    @Autowired
    private SentimentAnalysisUtil sentimentAnalysisUtil;

    private final ExecutorService executor = Executors.newCachedThreadPool();

    @GetMapping("/digital-human-page")
    public String digitalHumanPage() {
        return "digital-human-page";
    }

    @PostMapping("/api/chat")
    @ResponseBody
    public Map<String, String> chat(@RequestBody Map<String, String> param) {
        String question = param.get("question");
        log.info("📥 收到用户问题: {}", question);
        
        if (question == null || question.trim().isEmpty()) {
            question = "用户没有输入问题";
        }

        try {
            List<Float> queryEmbedding = EmbeddingUtil.getEmbedding(question);
            log.info("✅ 向量生成成功，维度: {}", queryEmbedding.size());

            List<MilvusUtil.VectorResult> results = MilvusUtil.search(queryEmbedding, 12);
            log.info("🔍 Milvus 检索结果数量: {}", results.size());
            
            for (int i = 0; i < results.size(); i++) {
                MilvusUtil.VectorResult result = results.get(i);
                log.info("  [{}] 相似度: {}, 文本: {}", i+1, result.getScore(), 
                        result.getText().substring(0, Math.min(50, result.getText().length())) + "...");
            }

            String context = results.stream()
                    .map(MilvusUtil.VectorResult::getText)
                    .collect(Collectors.joining("\n\n"));

            log.info("📝 构建的上下文长度: {} 字符", context.length());

            String prompt = "你是灵山胜景的数字导游，回答必须简洁准确。\n\n"
                    + "参考知识（可能包含多个景点信息，请提取与问题相关的部分）：\n"
                    + context + "\n\n"
                    + "用户问题：" + question + "\n\n"
                    + "要求：\n"
                    + "1. 如果参考知识中有相关信息，请基于它回答\n"
                    + "2. 如果参考知识中没有相关信息，请如实说不知道\n"
                    + "3. 回答控制在100字以内";

            String answer = doubaoChatUtil.chat(prompt);
            log.info("💬 AI 回答: {}", answer.substring(0, Math.min(100, answer.length())) + "...");

            InteractionLog logEntry = new InteractionLog();
            logEntry.setUserQuestion(question);
            logEntry.setAiAnswer(answer);
            // 情感分析：基于用户问题+AI回答综合判断
            String emotionTag = sentimentAnalysisUtil.analyzeSentimentTag(question, answer);
            logEntry.setEmotionTag(emotionTag);
            logEntry.setCreateTime(LocalDateTime.now());
            interactionLogService.saveLog(logEntry);

            Map<String, String> result = new HashMap<>();
            result.put("answer", answer);
            return result;

        } catch (Exception e) {
            log.error("❌ 处理聊天请求失败", e);
            e.printStackTrace();
            Map<String, String> result = new HashMap<>();
            result.put("answer", "抱歉，系统繁忙，请稍后再试。");
            return result;
        }
    }

    @GetMapping(value = "/api/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @ResponseBody
    public SseEmitter streamChat(@RequestParam String question) {
        SseEmitter emitter = new SseEmitter(60000L);
        
        final String finalQuestion = (question == null || question.trim().isEmpty()) 
                ? "用户没有输入问题" 
                : question;
        
        executor.execute(() -> {
            try {
                List<Float> queryEmbedding = EmbeddingUtil.getEmbedding(finalQuestion);
                List<MilvusUtil.VectorResult> results = MilvusUtil.search(queryEmbedding, 12);

                String context = results.stream()
                        .map(MilvusUtil.VectorResult::getText)
                        .collect(Collectors.joining("\n\n"));

                String prompt = "你是灵山胜景的数字导游，回答必须简洁准确。\n\n"
                        + "参考知识：\n" + context + "\n\n"
                        + "用户问题：" + finalQuestion + "\n\n"
                        + "要求：\n"
                        + "1. 有相关信息就基于它回答\n"
                        + "2. 没有相关信息就说不知道\n"
                        + "3. 100字以内";

                String answer = doubaoChatUtil.chat(prompt);

                final InteractionLog log = new InteractionLog();
                log.setUserQuestion(finalQuestion);
                log.setAiAnswer(answer);
                // 情感分析：基于用户问题+AI回答综合判断
                String emotionTag = sentimentAnalysisUtil.analyzeSentimentTag(finalQuestion, answer);
                log.setEmotionTag(emotionTag);
                log.setCreateTime(LocalDateTime.now());
                interactionLogService.saveLog(log);

                emitter.send(SseEmitter.event()
                        .name("message")
                        .data(answer));
                
                emitter.send(SseEmitter.event()
                        .name("complete")
                        .data("[DONE]"));
                
                emitter.complete();

            } catch (IOException e) {
                emitter.completeWithError(e);
            } catch (Exception e) {
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    @GetMapping("/api/digital-human/config")
    @ResponseBody
    public Map<String, Object> getDigitalHumanConfig() {
        Map<String, Object> result = new HashMap<>();
        try {
            DigitalHumanConfig config = digitalHumanService.getActiveConfig();
            if (config != null) {
                result.put("code", 200);
                result.put("data", config);
            } else {
                result.put("code", 404);
                result.put("msg", "未找到激活的数字人配置");
            }
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 500);
            result.put("msg", "获取配置失败");
        }
        return result;
    }
}
