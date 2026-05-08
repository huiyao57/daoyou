package com.scenic.util;

import io.milvus.client.MilvusServiceClient;
import io.milvus.param.ConnectParam;
import io.milvus.param.dml.InsertParam;
import io.milvus.param.dml.SearchParam;
import io.milvus.param.MetricType;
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
        } catch (Exception e) {
            log.warn("⚠️ MilvusUtil 初始化失败: {}。向量功能将不可用，但应用将继续启动。", e.getMessage());
            milvusClient = null;
        }
    }

    /**
     * 插入向量数据
     */
    public static void insertVectors(List<String> texts, List<List<Double>> vectors) {
        if (milvusClient == null) {
            log.error("Milvus 客户端未初始化，无法插入数据。");
            return;
        }
        try {
            List<InsertParam.Field> fields = new ArrayList<>();
            fields.add(new InsertParam.Field("text", texts));
            fields.add(new InsertParam.Field("vector", vectors));

            InsertParam insertParam = InsertParam.newBuilder()
                    .withCollectionName(COLLECTION_NAME)
                    .withFields(fields)
                    .build();

            milvusClient.insert(insertParam);
            log.info("✅ 向量数据插入成功");
        } catch (Exception e) {
            log.error("插入向量数据失败: {}", e.getMessage());
        }
    }

    /**
     * 检索相似文本
     */
    public static List<VectorResult> search(List<Double> queryVector, int topK) {
        if (milvusClient == null) {
            log.error("Milvus 客户端未初始化，无法检索。");
            return new ArrayList<>();
        }
        try {
            List<List<Float>> floatVectors = new ArrayList<>();
            List<Float> floatQuery = new ArrayList<>();
            for (Double d : queryVector) {
                floatQuery.add(d.floatValue());
            }
            floatVectors.add(floatQuery);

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
