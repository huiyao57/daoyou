package com.scenic.config;

import io.milvus.client.MilvusServiceClient;
import io.milvus.grpc.DataType;
import io.milvus.param.ConnectParam;
import io.milvus.param.R;
import io.milvus.param.collection.CreateCollectionParam;
import io.milvus.param.collection.HasCollectionParam;
import io.milvus.param.collection.FieldType;
import io.milvus.param.index.CreateIndexParam;
import io.milvus.param.IndexType;
import io.milvus.param.MetricType;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;

@Configuration
public class MilvusInitConfig {

    private static final String COLLECTION_NAME = "knowledge_vector";
    private static final String HOST = "localhost";
    private static final int PORT = 19530;

    @PostConstruct
    public void init() {
        MilvusServiceClient client = new MilvusServiceClient(
                ConnectParam.newBuilder().withHost(HOST).withPort(PORT).build()
        );

        try {
            // 1. 检查集合是否存在 (返回值是 R<Boolean>)
            R<Boolean> response = client.hasCollection(
                    HasCollectionParam.newBuilder()
                            .withCollectionName(COLLECTION_NAME)
                            .build()
            );

            // 如果 response.getData() 为 false，说明不存在
            if (!response.getData()) {
                // 2. 创建集合
                FieldType idField = FieldType.newBuilder()
                        .withName("id")
                        .withDataType(DataType.Int64)
                        .withPrimaryKey(true)
                        .withAutoID(true)
                        .build();

                FieldType textField = FieldType.newBuilder()
                        .withName("text")
                        .withDataType(DataType.VarChar)
                        .withMaxLength(65535)
                        .build();

                FieldType vectorField = FieldType.newBuilder()
                        .withName("vector")
                        .withDataType(DataType.FloatVector)
                        .withDimension(1024) // 确保与豆包 Embedding 维度一致
                        .build();

                client.createCollection(
                        CreateCollectionParam.newBuilder()
                                .withCollectionName(COLLECTION_NAME)
                                .addFieldType(idField)
                                .addFieldType(textField)
                                .addFieldType(vectorField)
                                .build()
                );

                // 3. 创建索引
                client.createIndex(
                        CreateIndexParam.newBuilder()
                                .withCollectionName(COLLECTION_NAME)
                                .withFieldName("vector")
                                .withIndexType(IndexType.IVF_FLAT)
                                .withMetricType(MetricType.COSINE)
                                .withExtraParam("{\"nlist\":128}")
                                .build()
                );

                System.out.println("✅ Milvus 集合创建成功！");
            } else {
                System.out.println("⚠️ Milvus 集合已存在，跳过创建。");
            }
        } catch (Exception e) {
            System.err.println("❌ Milvus 初始化失败：" + e.getMessage());
            e.printStackTrace();
        } finally {
            client.close();
        }
    }
}
