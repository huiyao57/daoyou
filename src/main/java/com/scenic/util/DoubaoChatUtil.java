package com.scenic.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Component
public class DoubaoChatUtil {

    private static final Logger log = LoggerFactory.getLogger(DoubaoChatUtil.class);

    // 你的豆包 API Key
    private static final String API_KEY = "a1423e7a-62be-49a8-a3be-3dc5fcc2e37e";
    private static final String API_URL = "https://ark.cn-beijing.volces.com/api/v3/chat/completions";
    // 你的对话模型 ID
    private static final String MODEL = "ep-20260410215855-v2m72";

    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();

    public String chat(String prompt) {
        try {
            JSONObject body = new JSONObject();
            body.put("model", MODEL);

            JSONArray messages = new JSONArray();
            JSONObject userMsg = new JSONObject();
            userMsg.put("role", "user");
            userMsg.put("content", prompt);
            messages.add(userMsg);
            body.put("messages", messages);

            Request request = new Request.Builder()
                    .url(API_URL)
                    .addHeader("Authorization", "Bearer " + API_KEY)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(body.toJSONString(), MediaType.parse("application/json")))
                    .build();

            Response response = HTTP_CLIENT.newCall(request).execute();
            if (response.isSuccessful() && response.body() != null) {
                JSONObject result = JSON.parseObject(response.body().string());
                JSONArray choices = result.getJSONArray("choices");
                if (choices != null && !choices.isEmpty()) {
                    JSONObject choice = choices.getJSONObject(0);
                    JSONObject message = choice.getJSONObject("message");
                    return message.getString("content");
                }
            }
            return "抱歉，我暂时无法回答你的问题。";
        } catch (IOException e) {
            log.error("调用豆包 API 失败", e);
            return "系统繁忙，请稍后再试。";
        }
    }
}
