package com.medimind.agent.ai.config;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.milvus.MilvusEmbeddingStore;
import io.milvus.common.clientenum.ConsistencyLevelEnum;
import io.milvus.param.IndexType;
import io.milvus.param.MetricType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MilvusVectorConfig {

    @Bean
    public EmbeddingStore<TextSegment> doctorEmbeddingStore(
            @Value("${medimind.vector.milvus.host}") String host,
            @Value("${medimind.vector.milvus.port}") Integer port,
            @Value("${medimind.vector.milvus.collection-name}") String collectionName,
            @Value("${medimind.vector.milvus.dimension}") Integer dimension,
            @Value("${medimind.vector.milvus.auto-flush-on-insert:true}") Boolean autoFlushOnInsert
    ) {
        return MilvusEmbeddingStore.builder()
                .host(host)
                .port(port)
                .collectionName(collectionName)
                .dimension(dimension)
                .indexType(IndexType.FLAT)
                .metricType(MetricType.COSINE)
                .consistencyLevel(ConsistencyLevelEnum.EVENTUALLY)
                .autoFlushOnInsert(autoFlushOnInsert)
                .build();
    }
}
