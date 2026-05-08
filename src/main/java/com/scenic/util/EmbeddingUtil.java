package com.scenic.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EmbeddingUtil {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingUtil.class);

    // Python 服务地址
    private static final String PYTHON_EMBEDDING_URL = "http://localhost:8000/embedding";

    private static final RestTemplate restTemplate = new RestTemplate();

    /**
     * 获取单个文本的向量
     */
    public static List<Double> getEmbedding(String text) {
        try {
            List<String> texts = List.of(text);
            List<List<Double>> result = getEmbeddings(texts);
            return result.get(0);
        } catch (Exception e) {
            log.error("获取向量失败: {}", e.getMessage(), e);
            throw new RuntimeException("获取向量失败: " + e.getMessage(), e);
        }
    }

    /**
     * 批量获取文本向量 - 调用 Python 服务
     */
    public static List<List<Double>> getEmbeddings(List<String> texts) {
        try {
            // 构造请求体
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("texts", texts);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            log.info("调用 Python Embedding 服务，文本数量: {}", texts.size());

            // 发送 POST 请求
            ResponseEntity<String> response = restTemplate.postForEntity(
                PYTHON_EMBEDDING_URL,
                entity,
                String.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                JSONObject result = JSON.parseObject(response.getBody());
                JSONArray embeddings = result.getJSONArray("embeddings");

                List<List<Double>> allVectors = new ArrayList<>();
                for (int i = 0; i < embeddings.size(); i++) {
                    JSONArray embedding = embeddings.getJSONArray(i);
                    List<Double> vector = new ArrayList<>();
                    for (int j = 0; j < embedding.size(); j++) {
                        vector.add(embedding.getDouble(j));
                    }
                    allVectors.add(vector);
                }

                log.info("向量生成成功，共 {} 个向量", allVectors.size());
                return allVectors;
            } else {
                throw new RuntimeException("Python 服务返回异常: " + response.getStatusCode());
            }

        } catch (Exception e) {
            log.error("调用 Python Embedding 服务失败: {}", e.getMessage(), e);
            throw new RuntimeException("调用 Python Embedding 服务失败: " + e.getMessage(), e);
        }
    }
}
