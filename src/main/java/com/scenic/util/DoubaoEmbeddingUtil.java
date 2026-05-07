package com.scenic.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class DoubaoEmbeddingUtil {

    // 替换为你的真实 API Key
    private static final String API_KEY = "a1423e7a-62be-49a8-a3be-3dc5fcc2e37e";
    private static final String API_URL = "https://ark.cn-beijing.volces.com/api/v3/embeddings";
    // 替换为你的 Embedding 模型 ID（如 text-embedding）
    private static final String MODEL = "ep-bi-20260331155934-2rh56";

    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();

    /**
     * 获取单段文本的向量
     */
    public static List<Double> getEmbedding(String text) {
        try {
            JSONObject body = new JSONObject();
            body.put("model", MODEL);
            body.put("input", text);

            Request request = new Request.Builder()
                    .url(API_URL)
                    .addHeader("Authorization", "Bearer " + API_KEY)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(body.toJSONString(), MediaType.parse("application/json")))
                    .build();

            Response response = HTTP_CLIENT.newCall(request).execute();
            if (response.isSuccessful() && response.body() != null) {
                JSONObject result = JSON.parseObject(response.body().string());
                JSONArray data = result.getJSONArray("data");
                if (data != null && !data.isEmpty()) {
                    JSONArray embedding = data.getJSONObject(0).getJSONArray("embedding");
                    List<Double> vector = new ArrayList<>();
                    for (int i = 0; i < embedding.size(); i++) {
                        vector.add(embedding.getDouble(i));
                    }
                    return vector;
                }
            }
            throw new RuntimeException("获取向量失败");
        } catch (IOException e) {
            throw new RuntimeException("调用 Embedding API 失败", e);
        }
    }

    /**
     * 批量获取向量
     */
    public static List<List<Double>> getEmbeddings(List<String> texts) {
        List<List<Double>> allVectors = new ArrayList<>();
        for (String text : texts) {
            allVectors.add(getEmbedding(text));
        }
        return allVectors;
    }
}
