package com.scenic.util;

import io.milvus.client.MilvusServiceClient;
import io.milvus.param.ConnectParam;
import io.milvus.param.dml.DeleteParam;
import io.milvus.param.dml.InsertParam;
import io.milvus.param.dml.SearchParam;
import io.milvus.param.collection.GetCollectionStatisticsParam;
import io.milvus.param.MetricType;
import io.milvus.response.GetCollStatResponseWrapper;
import io.milvus.response.SearchResultsWrapper;
import lombok.Data;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class MilvusUtil {

    private static final Logger log = LoggerFactory.getLogger(MilvusUtil.class);

    // 静态变量，供静态方法使用
    private static String HOST;
    private static int PORT;
    private static String COLLECTION_NAME;

    // Spring 注入配置到静态变量
    @Value("${milvus.host}")
    public void setHost(String host) { MilvusUtil.HOST = host; }

    @Value("${milvus.port}")
    public void setPort(int port) { MilvusUtil.PORT = port; }

    @Value("${milvus.collection-name}")
    public void setCollectionName(String name) { MilvusUtil.COLLECTION_NAME = name; }

    private static MilvusServiceClient milvusClient;

    @PostConstruct
    public void init() {
        try {
            log.info("🔄 MilvusUtil 正在初始化连接... [{}:{}]", HOST, PORT);
            milvusClient = new MilvusServiceClient(
                    ConnectParam.newBuilder()
                            .withHost(HOST)
                            .withPort(PORT)
                            .withConnectTimeout(5, TimeUnit.SECONDS)
                            .build()
            );
            log.info("✅ MilvusUtil 连接成功！");
            
            // 打印集合统计信息
            printCollectionStats();
        } catch (Exception e) {
            log.warn("⚠️ MilvusUtil 初始化失败: {}。向量功能将不可用，但应用将继续启动。", e.getMessage());
            milvusClient = null;
        }
    }

    /**
     * 打印集合统计信息（行数）
     */
    private static void printCollectionStats() {
        if (milvusClient == null) return;
        
        try {
            var response = milvusClient.getCollectionStatistics(
                GetCollectionStatisticsParam.newBuilder()
                    .withCollectionName(COLLECTION_NAME)
                    .build()
            );
            
            GetCollStatResponseWrapper wrapper = new GetCollStatResponseWrapper(response.getData());
            long rowCount = wrapper.getRowCount();
            
            log.info("📊 Milvus 集合 [{}] 当前行数: {}", COLLECTION_NAME, rowCount);
        } catch (Exception e) {
            log.warn("获取集合统计信息失败: {}", e.getMessage());
        }
    }

    /**
     * 获取集合行数（供外部调用）
     */
    public static long getRowCount() {
        if (milvusClient == null) {
            log.error("Milvus 客户端未初始化");
            return 0;
        }
        
        try {
            var response = milvusClient.getCollectionStatistics(
                GetCollectionStatisticsParam.newBuilder()
                    .withCollectionName(COLLECTION_NAME)
                    .build()
            );
            
            GetCollStatResponseWrapper wrapper = new GetCollStatResponseWrapper(response.getData());
            return wrapper.getRowCount();
        } catch (Exception e) {
            log.error("获取集合行数失败: {}", e.getMessage());
            return 0;
        }
    }

    /**
     * 插入向量数据（带知识库ID关联）
     */
    public static void insertVectors(Long knowledgeId, List<String> texts, List<List<Float>> vectors)
    {
        if (milvusClient == null) {
            log.error("Milvus 客户端未初始化，无法插入数据。");
            return;
        }
        try {
            List<InsertParam.Field> fields = new ArrayList<>();
            fields.add(new InsertParam.Field("text", texts));
            fields.add(new InsertParam.Field("vector", vectors));

            // 为每条文本关联同一个 knowledgeId
            List<Long> knowledgeIds = new ArrayList<>();
            for (int i = 0; i < texts.size(); i++) {
                knowledgeIds.add(knowledgeId);
            }
            fields.add(new InsertParam.Field("knowledge_id", knowledgeIds));

            InsertParam insertParam = InsertParam.newBuilder()
                    .withCollectionName(COLLECTION_NAME)
                    .withFields(fields)
                    .build();

            milvusClient.insert(insertParam);
            log.info("✅ 向量数据插入成功，共 {} 条，关联知识库 ID: {}", texts.size(), knowledgeId);

            printCollectionStats();
        } catch (Exception e) {
            log.error("❌ 插入向量数据失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 插入向量数据（向后兼容，无 knowledgeId）
     */
    public static void insertVectors(List<String> texts, List<List<Float>> vectors) {
        insertVectors(0L, texts, vectors);
    }

    /**
     * 按 knowledge_id 删除向量数据
     */
    public static void deleteByKnowledgeId(Long knowledgeId) {
        if (milvusClient == null) {
            log.error("Milvus 客户端未初始化，无法删除数据。");
            return;
        }
        try {
            DeleteParam deleteParam = DeleteParam.newBuilder()
                    .withCollectionName(COLLECTION_NAME)
                    .withExpr("knowledge_id in [" + knowledgeId + "]")
                    .build();

            var response = milvusClient.delete(deleteParam);
            log.info("✅ 已删除知识库 ID {} 的向量数据", knowledgeId);

            printCollectionStats();
        } catch (Exception e) {
            log.error("❌ 删除向量数据失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 检索相似文本
     */
    public static List<VectorResult> search(List<Float> queryVector, int topK) {
        if (milvusClient == null) {
            log.error("Milvus 客户端未初始化，无法检索。");
            return new ArrayList<>();
        }
        try {
            List<List<Float>> floatVectors = new ArrayList<>();
            floatVectors.add(queryVector);

            SearchParam searchParam = SearchParam.newBuilder()
                    .withCollectionName(COLLECTION_NAME)
                    .withMetricType(MetricType.COSINE)
                    .withOutFields(List.of("text"))
                    .withTopK(topK)
                    .withVectors(floatVectors)
                    .withVectorFieldName("vector")
                    .build();

            var response = milvusClient.search(searchParam);
            SearchResultsWrapper wrapper = new SearchResultsWrapper(response.getData().getResults());

            List<VectorResult> results = new ArrayList<>();
            int actualSize = Math.min(topK, wrapper.getIDScore(0).size());
            for (int i = 0; i < actualSize; i++) {
                String text = (String) wrapper.getFieldData("text", 0).get(i);
                float score = wrapper.getIDScore(0).get(i).getScore();
                results.add(new VectorResult(text, score));
            }

            return results;
        } catch (Exception e) {
            log.error("检索向量失败: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    @Data
    public static class VectorResult {
        private String text;
        private float score;

        public VectorResult(String text, float score) {
            this.text = text;
            this.score = score;
        }
    }
}
