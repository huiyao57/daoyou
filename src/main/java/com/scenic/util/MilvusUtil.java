package com.scenic.util;

import io.milvus.client.MilvusServiceClient;
import io.milvus.grpc.DataType;
import io.milvus.param.ConnectParam;
import io.milvus.param.dml.InsertParam;
import io.milvus.param.dml.SearchParam;
import io.milvus.response.SearchResultsWrapper;
import lombok.Data;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;

@Component
public class MilvusUtil {

    private static final String HOST = "localhost";
    private static final int PORT = 19530;
    private static final String COLLECTION_NAME = "knowledge_vector";

    private static MilvusServiceClient milvusClient;

    @PostConstruct
    public void init() {
        milvusClient = new MilvusServiceClient(
                ConnectParam.newBuilder()
                        .withHost(HOST)
                        .withPort(PORT)
                        .build()
        );
    }

    /**
     * 插入向量数据
     */
    public static void insertVectors(List<String> texts, List<List<Double>> vectors) {
        List<InsertParam.Field> fields = new ArrayList<>();

        fields.add(new InsertParam.Field("text", DataType.VarChar, texts));
        fields.add(new InsertParam.Field("vector", DataType.FloatVector, vectors));

        InsertParam insertParam = InsertParam.newBuilder()
                .withCollectionName(COLLECTION_NAME)
                .withFields(fields)
                .build();

        milvusClient.insert(insertParam);
        milvusClient.flushCollection(COLLECTION_NAME);
    }

    /**
     * 检索相似文本
     */
    public static List<VectorResult> search(List<Double> queryVector, int topK) {
        List<List<Float>> floatVectors = new ArrayList<>();
        List<Float> floatQuery = new ArrayList<>();
        for (Double d : queryVector) {
            floatQuery.add(d.floatValue());
        }
        floatVectors.add(floatQuery);

        SearchParam searchParam = SearchParam.newBuilder()
                .withCollectionName(COLLECTION_NAME)
                .withMetricType(io.milvus.param.MetricType.COSINE)
                .withOutFields(List.of("text"))
                .withTopK(topK)
                .withVectors(floatVectors)
                .withVectorFieldName("vector")
                .build();

        var response = milvusClient.search(searchParam);
        SearchResultsWrapper wrapper = new SearchResultsWrapper(response.getData().getResults());

        List<VectorResult> results = new ArrayList<>();
        for (int i = 0; i < topK; i++) {
            String text = (String) wrapper.getFieldData("text", 0).get(i);
            float score = wrapper.getIDScore(0).get(i).getScore();
            results.add(new VectorResult(text, score));
        }

        return results;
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
