package com.scenic.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 情感分析工具类
 * 采用「大模型精准分析 + 本地词典兜底」双模式策略
 * - 主模式：调用豆包大模型进行深度情感理解，准确率高
 * - 兜底模式：基于中文情感词典的规则匹配，响应快、不依赖网络
 */
@Component
public class SentimentAnalysisUtil {

    private static final Logger log = LoggerFactory.getLogger(SentimentAnalysisUtil.class);

    private static final String API_KEY = "a1423e7a-62be-49a8-a3be-3dc5fcc2e37e";
    private static final String API_URL = "https://ark.cn-beijing.volces.com/api/v3/chat/completions";
    private static final String MODEL = "ep-20260410215855-v2m72";

    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build();

    // ==================== 积极情感词库 ====================
    private static final Set<String> POSITIVE_WORDS = new HashSet<>(Arrays.asList(
            // 赞美类
            "好", "棒", "赞", "美", "漂亮", "好看", "壮观", "震撼", "雄伟", "庄严",
            "精彩", "出色", "优秀", "不错", "很好", "非常好", "太好了", "真棒", "真赞",
            "喜欢", "爱", "满意", "开心", "高兴", "愉快", "舒服", "享受", "值得",
            // 惊叹类
            "哇", "厉害", "牛", "绝了", "完美", "极致", "顶级", "一流", "超级",
            // 感谢类
            "谢谢", "感谢", "多谢", "辛苦了", "有心了",
            // 推荐类
            "推荐", "值得去", "必去", "必看", "不能错过", "物超所值", "划算",
            // 文化类正面
            "有意义", "有内涵", "有深度", "学到了", "长知识", "涨见识", "不虚此行",
            // 服务类正面
            "专业", "贴心", "周到", "详细", "清楚", "明白", "耐心"
    ));

    // ==================== 消极情感词库 ====================
    private static final Set<String> NEGATIVE_WORDS = new HashSet<>(Arrays.asList(
            // 不满类
            "不好", "差", "烂", "糟糕", "失望", "不满意", "一般般", "也就那样",
            "不行", "太差", "很烂", "垃圾", "坑", "坑爹", "骗人",
            // 抱怨类
            "太贵", "不值", "不划算", "浪费", "无聊", "没意思", "没什么好看",
            "人太多", "拥挤", "排队", "等太久", "慢",
            // 负面情绪
            "生气", "郁闷", "烦", "讨厌", "后悔", "遗憾", "可惜",
            // 服务类负面
            "不清楚", "不知道", "答非所问", "不对", "错误", "不准", "敷衍"
    ));

    // ==================== 否定词（用于反转情感） ====================
    private static final Set<String> NEGATION_WORDS = new HashSet<>(Arrays.asList(
            "不", "没", "没有", "别", "勿", "非", "无", "未", "莫"
    ));

    // ==================== 程度副词（加强/减弱情感强度） ====================
    private static final Map<String, Double> DEGREE_WORDS = new HashMap<>();
    static {
        DEGREE_WORDS.put("非常", 2.0);
        DEGREE_WORDS.put("特别", 2.0);
        DEGREE_WORDS.put("超级", 2.0);
        DEGREE_WORDS.put("极其", 2.5);
        DEGREE_WORDS.put("很", 1.5);
        DEGREE_WORDS.put("挺", 1.2);
        DEGREE_WORDS.put("比较", 1.2);
        DEGREE_WORDS.put("有点", 0.6);
        DEGREE_WORDS.put("稍微", 0.6);
        DEGREE_WORDS.put("不太", 0.8);
    }

    /**
     * 情感分析结果
     */
    public static class SentimentResult {
        private String sentiment;   // 积极 / 中性 / 消极
        private double score;       // 情感分值 -1 ~ 1
        private double confidence;  // 置信度 0 ~ 1
        private List<String> keywords; // 情感关键词

        public SentimentResult() {
            this.sentiment = "中性";
            this.score = 0.0;
            this.confidence = 0.5;
            this.keywords = new ArrayList<>();
        }

        public String getSentiment() { return sentiment; }
        public void setSentiment(String sentiment) { this.sentiment = sentiment; }
        public double getScore() { return score; }
        public void setScore(double score) { this.score = score; }
        public double getConfidence() { return confidence; }
        public void setConfidence(double confidence) { this.confidence = confidence; }
        public List<String> getKeywords() { return keywords; }
        public void setKeywords(List<String> keywords) { this.keywords = keywords; }
    }

    /**
     * 综合情感分析（优先大模型，失败则走本地词典）
     * @param text 待分析文本（用户问题 + AI回答 拼接）
     * @return 情感分析结果
     */
    public SentimentResult analyze(String text) {
        if (text == null || text.trim().isEmpty()) {
            return new SentimentResult();
        }

        // 优先使用大模型分析（更准确）
        try {
            SentimentResult result = analyzeByLLM(text);
            if (result != null && result.getConfidence() > 0.3) {
                log.debug("大模型情感分析完成: {} (score={}, confidence={})",
                        result.getSentiment(), result.getScore(), result.getConfidence());
                return result;
            }
        } catch (Exception e) {
            log.warn("大模型情感分析失败，降级使用本地词典: {}", e.getMessage());
        }

        // 兜底：本地词典规则匹配
        return analyzeByDictionary(text);
    }

    /**
     * 基于大模型的深度情感分析
     */
    private SentimentResult analyzeByLLM(String text) {
        String prompt = buildSentimentPrompt(text);

        try {
            JSONObject body = new JSONObject();
            body.put("model", MODEL);
            body.put("temperature", 0.1); // 低温度，保证输出稳定

            JSONObject systemMsg = new JSONObject();
            systemMsg.put("role", "system");
            systemMsg.put("content", "你是专业的中文情感分析专家。请严格按照JSON格式输出，不要输出任何额外文字。");

            JSONObject userMsg = new JSONObject();
            userMsg.put("role", "user");
            userMsg.put("content", prompt);

            List<JSONObject> messages = Arrays.asList(systemMsg, userMsg);
            body.put("messages", messages);

            Request request = new Request.Builder()
                    .url(API_URL)
                    .addHeader("Authorization", "Bearer " + API_KEY)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(body.toJSONString(),
                            MediaType.parse("application/json")))
                    .build();

            Response response = HTTP_CLIENT.newCall(request).execute();
            if (response.isSuccessful() && response.body() != null) {
                JSONObject result = JSON.parseObject(response.body().string());
                var choices = result.getJSONArray("choices");
                if (choices != null && !choices.isEmpty()) {
                    String content = choices.getJSONObject(0)
                            .getJSONObject("message")
                            .getString("content");
                    return parseLLMResult(content);
                }
            }
        } catch (Exception e) {
            log.warn("大模型情感分析调用异常", e);
        }
        return null;
    }

    /**
     * 构建情感分析Prompt
     */
    private String buildSentimentPrompt(String text) {
        return "请分析以下景区游客交互文本的情感倾向，只输出JSON，不要解释。\n\n" +
                "分析文本：\"" + text + "\"\n\n" +
                "输出格式要求（严格JSON）：\n" +
                "{\n" +
                "  \"sentiment\": \"积极/中性/消极三选一\",\n" +
                "  \"score\": 数值-1到1之间，正数积极负数消极,\n" +
                "  \"confidence\": 置信度0到1之间,\n" +
                "  \"keywords\": [\"情感关键词1\", \"情感关键词2\"，最多3个]\n" +
                "}\n\n" +
                "判断标准：\n" +
                "- 积极：包含赞美、感谢、满意、推荐、惊叹等正面情绪\n" +
                "- 消极：包含抱怨、不满、失望、批评、后悔等负面情绪\n" +
                "- 中性：普通提问、事实陈述、无明显情感倾向的内容（大部分正常问答都是中性）";
    }

    /**
     * 解析大模型返回的JSON结果
     */
    private SentimentResult parseLLMResult(String content) {
        try {
            // 提取JSON部分（防止大模型输出多余文字）
            String jsonStr = extractJson(content);
            JSONObject json = JSON.parseObject(jsonStr);

            SentimentResult result = new SentimentResult();
            result.setSentiment(normalizeSentiment(json.getString("sentiment")));
            result.setScore(json.getDoubleValue("score"));
            result.setConfidence(json.getDoubleValue("confidence"));

            var kwArray = json.getJSONArray("keywords");
            if (kwArray != null) {
                List<String> keywords = new ArrayList<>();
                for (int i = 0; i < kwArray.size(); i++) {
                    keywords.add(kwArray.getString(i));
                }
                result.setKeywords(keywords);
            }

            return result;
        } catch (Exception e) {
            log.warn("解析大模型情感分析结果失败: {}", content);
            return null;
        }
    }

    /**
     * 从文本中提取JSON字符串
     */
    private String extractJson(String text) {
        Pattern pattern = Pattern.compile("\\{[\\s\\S]*\\}");
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group();
        }
        return text;
    }

    /**
     * 标准化情感标签
     */
    private String normalizeSentiment(String sentiment) {
        if (sentiment == null) return "中性";
        String s = sentiment.trim();
        if (s.contains("积极") || s.contains("正面") || s.equals("positive")) return "积极";
        if (s.contains("消极") || s.contains("负面") || s.equals("negative")) return "消极";
        return "中性";
    }

    /**
     * 基于本地情感词典的规则分析（兜底方案）
     * 算法：
     * 1. 扫描文本，匹配积极/消极词
     * 2. 检测否定词反转情感
     * 3. 检测程度副词调整强度
     * 4. 综合计算情感分值
     */
    public SentimentResult analyzeByDictionary(String text) {
        SentimentResult result = new SentimentResult();
        List<String> keywords = new ArrayList<>();

        if (text == null || text.isEmpty()) {
            return result;
        }

        double totalScore = 0.0;
        int matchCount = 0;

        // 逐字扫描（中文不需要分词也能匹配，简单高效）
        for (String word : POSITIVE_WORDS) {
            if (text.contains(word)) {
                double weight = 1.0;

                // 检查前面是否有否定词（反转情感）
                int idx = text.indexOf(word);
                String before = idx > 4 ? text.substring(idx - 4, idx) : text.substring(0, idx);
                boolean negated = false;
                for (String neg : NEGATION_WORDS) {
                    if (before.contains(neg)) {
                        negated = true;
                        break;
                    }
                }

                // 检查程度副词
                for (Map.Entry<String, Double> entry : DEGREE_WORDS.entrySet()) {
                    if (before.contains(entry.getKey())) {
                        weight *= entry.getValue();
                        break;
                    }
                }

                if (negated) {
                    totalScore -= weight;
                } else {
                    totalScore += weight;
                    keywords.add(word);
                }
                matchCount++;
            }
        }

        for (String word : NEGATIVE_WORDS) {
            if (text.contains(word)) {
                double weight = 1.0;

                int idx = text.indexOf(word);
                String before = idx > 4 ? text.substring(idx - 4, idx) : text.substring(0, idx);
                boolean negated = false;
                for (String neg : NEGATION_WORDS) {
                    if (before.contains(neg)) {
                        negated = true;
                        break;
                    }
                }

                for (Map.Entry<String, Double> entry : DEGREE_WORDS.entrySet()) {
                    if (before.contains(entry.getKey())) {
                        weight *= entry.getValue();
                        break;
                    }
                }

                if (negated) {
                    totalScore += weight * 0.5; // 否定消极词算弱积极
                } else {
                    totalScore -= weight;
                    keywords.add(word);
                }
                matchCount++;
            }
        }

        // 归一化到 -1 ~ 1
        double normalizedScore;
        if (matchCount == 0) {
            normalizedScore = 0.0;
            result.setConfidence(0.6);
        } else {
            normalizedScore = Math.tanh(totalScore / 3.0); // tanh平滑归一化
            result.setConfidence(Math.min(0.9, 0.5 + Math.abs(normalizedScore) * 0.4));
        }

        result.setScore(normalizedScore);
        result.setKeywords(keywords);

        if (normalizedScore > 0.15) {
            result.setSentiment("积极");
        } else if (normalizedScore < -0.15) {
            result.setSentiment("消极");
        } else {
            result.setSentiment("中性");
        }

        return result;
    }

    /**
     * 便捷方法：直接获取情感标签字符串
     */
    public String analyzeSentimentTag(String userQuestion, String aiAnswer) {
        // 主要分析用户问题，也参考AI回答的语境
        String combined = "用户问：" + userQuestion + " | 回答：" + aiAnswer;
        SentimentResult result = analyze(combined);
        return result.getSentiment();
    }
}
