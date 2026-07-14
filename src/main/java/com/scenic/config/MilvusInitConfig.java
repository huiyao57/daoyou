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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import java.util.concurrent.TimeUnit;

@Configuration
public class MilvusInitConfig {

    private static final Logger log = LoggerFactory.getLogger(MilvusInitConfig.class);

    // 从 application.yaml 读取配置
    @Value("${milvus.host}")
    private String host;

    @Value("${milvus.port}")
    private int port;

    @Value("${milvus.collection-name}")
    private String collectionName;

    @PostConstruct
    public void init() {
        log.info("🔄 尝试初始化 Milvus 连接... [{}:{}]", host, port);
        
        MilvusServiceClient client = null;
        try {
            client = new MilvusServiceClient(
                    ConnectParam.newBuilder()
                            .withHost(host)
                            .withPort(port)
                            .withConnectTimeout(15, TimeUnit.SECONDS)
                            .build()
            );

            R<Boolean> response = client.hasCollection(
                    HasCollectionParam.newBuilder()
                            .withCollectionName(collectionName)
                            .build()
            );

            if (response.getStatus() != R.Status.Success.getCode()) {
                log.warn("️ Milvus 连接失败: {}。应用将继续启动，但向量检索功能不可用。", 
                        response.getMessage());
                return;
            }

            if (response.getData()) {
                log.warn("⚠️ 检测到旧集合 [{}]，正在删除并重建（维度从 1024 改为 768）...", collectionName);
                try {
                    client.dropCollection(
                            io.milvus.param.collection.DropCollectionParam.newBuilder()
                                    .withCollectionName(collectionName)
                                    .build()
                    );
                    log.info("✅ 旧集合已删除");
                } catch (Exception e) {
                    log.error("删除旧集合失败: {}", e.getMessage());
                    return;
                }
            }

            log.info("📦 正在创建 Milvus 集合: {}", collectionName);
                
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
                        .withDimension(768)
                        .build();

            FieldType knowledgeIdField = FieldType.newBuilder()
                        .withName("knowledge_id")
                        .withDataType(DataType.Int64)
                        .build();

            client.createCollection(
                        CreateCollectionParam.newBuilder()
                                .withCollectionName(collectionName)
                                .addFieldType(idField)
                                .addFieldType(textField)
                                .addFieldType(vectorField)
                                .addFieldType(knowledgeIdField)
                                .build()
                );

            client.createIndex(
                        CreateIndexParam.newBuilder()
                                .withCollectionName(collectionName)
                                .withFieldName("vector")
                                .withIndexType(IndexType.IVF_FLAT)
                                .withMetricType(MetricType.COSINE)
                                .withExtraParam("{\"nlist\":128}")
                                .build()
                );

            log.info("✅ Milvus 集合 [{}] 创建成功！", collectionName);
        } catch (Exception e) {
            log.warn("⚠️ Milvus 初始化失败: {}。应用将继续启动，但向量检索功能不可用。", e.getMessage());
            log.debug("Milvus 详细错误信息", e);
        } finally {
            if (client != null) {
                try {
                    client.close();
                } catch (Exception e) {
                    log.debug("关闭 Milvus 客户端异常", e);
                }
            }
        }
    }
}
