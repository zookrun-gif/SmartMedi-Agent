package com.medimind.agent.ai.rag;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.medimind.agent.biz.entity.Doctor;
import com.medimind.agent.biz.mapper.DoctorMapper;
import com.medimind.agent.common.exception.BusinessException;
import com.medimind.agent.common.exception.GlobalErrorCode;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.filter.Filter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;

@Repository
public class DoctorVectorRepository {

    private static final Logger log = LoggerFactory.getLogger(DoctorVectorRepository.class);
    private static final int DEFAULT_TOP_K = 5;
    private static final int MAX_TOP_K = 20;
    private static final String METADATA_SOURCE = "source";
    private static final String METADATA_DOCTOR = "doctor";
    private static final String METADATA_DOCTOR_ID = "doctor_id";
    private static final String METADATA_DEPARTMENT = "department";

    private final DoctorMapper doctorMapper;
    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;

    public DoctorVectorRepository(
            DoctorMapper doctorMapper,
            EmbeddingModel embeddingModel,
            EmbeddingStore<TextSegment> embeddingStore
    ) {
        this.doctorMapper = doctorMapper;
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
    }

    public void importAllDoctors() {
        List<Doctor> doctors = doctorMapper.selectList(new LambdaQueryWrapper<Doctor>()
                .orderByAsc(Doctor::getId));
        if (doctors.isEmpty()) {
            log.warn("医生向量导入跳过，MySQL医生数据为空");
            return;
        }

        List<TextSegment> segments = doctors.stream()
                .map(this::toTextSegment)
                .toList();
        List<Embedding> embeddings = embeddingModel.embedAll(segments).content();

        embeddingStore.removeAll(metadataKey(METADATA_SOURCE).isEqualTo(METADATA_DOCTOR));
        embeddingStore.addAll(embeddings, segments);
        log.info("医生向量导入完成，医生数量={}", doctors.size());
    }

    public List<Doctor> searchTopDoctors(String userQuery, int topK) {
        return searchTopDoctors(userQuery, topK, null);
    }

    public List<Doctor> searchTopDoctors(String userQuery, int topK, String department) {
        String normalizedQuery = normalizeQuery(userQuery);
        int normalizedTopK = normalizeTopK(topK);

        Embedding queryEmbedding = embeddingModel.embed(normalizedQuery).content();
        var requestBuilder = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(normalizedTopK);

        Filter filter = buildFilter(department);
        if (filter != null) {
            requestBuilder.filter(filter);
        }

        EmbeddingSearchResult<TextSegment> searchResult = embeddingStore.search(requestBuilder.build());
        List<Long> doctorIds = extractDoctorIds(searchResult.matches());
        if (doctorIds.isEmpty()) {
            return List.of();
        }

        Map<Long, Doctor> doctorMap = doctorMapper.selectBatchIds(doctorIds).stream()
                .collect(Collectors.toMap(Doctor::getId, Function.identity()));

        List<Doctor> orderedDoctors = new ArrayList<>(doctorIds.size());
        for (Long doctorId : doctorIds) {
            Doctor doctor = doctorMap.get(doctorId);
            if (doctor != null) {
                orderedDoctors.add(doctor);
            }
        }
        log.info("医生向量检索完成，查询={}，科室过滤={}，返回数量={}",
                normalizedQuery, normalizeDepartmentForLog(department), orderedDoctors.size());
        return orderedDoctors;
    }

    private TextSegment toTextSegment(Doctor doctor) {
        String embeddingText = DoctorEmbeddingTextBuilder.build(doctor);
        Metadata metadata = Metadata.from(Map.of(
                METADATA_SOURCE, METADATA_DOCTOR,
                METADATA_DOCTOR_ID, doctor.getId(),
                METADATA_DEPARTMENT, doctor.getDepartment()
        ));
        return TextSegment.from(embeddingText, metadata);
    }

    private Filter buildFilter(String department) {
        if (department == null || department.isBlank()) {
            return metadataKey(METADATA_SOURCE).isEqualTo(METADATA_DOCTOR);
        }
        return metadataKey(METADATA_SOURCE).isEqualTo(METADATA_DOCTOR)
                .and(metadataKey(METADATA_DEPARTMENT).isEqualTo(department.trim()));
    }

    private List<Long> extractDoctorIds(List<EmbeddingMatch<TextSegment>> matches) {
        Set<Long> doctorIds = new LinkedHashSet<>();
        for (EmbeddingMatch<TextSegment> match : matches) {
            TextSegment segment = match.embedded();
            if (segment == null || segment.metadata() == null) {
                continue;
            }
            Long doctorId = readLong(segment.metadata().toMap().get(METADATA_DOCTOR_ID));
            if (doctorId != null) {
                doctorIds.add(doctorId);
            }
        }
        return new ArrayList<>(doctorIds);
    }

    private Long readLong(Object value) {
        if (value instanceof Long longValue) {
            return longValue;
        }
        if (value instanceof Integer integerValue) {
            return integerValue.longValue();
        }
        if (value instanceof Number numberValue) {
            return numberValue.longValue();
        }
        if (value instanceof String stringValue && !stringValue.isBlank()) {
            return Long.parseLong(stringValue);
        }
        return null;
    }

    private String normalizeQuery(String userQuery) {
        if (userQuery == null || userQuery.isBlank()) {
            throw new BusinessException(GlobalErrorCode.PARAM_VALIDATION_FAILED, "检索内容不能为空");
        }
        return userQuery.trim();
    }

    private int normalizeTopK(int topK) {
        if (topK <= 0) {
            return DEFAULT_TOP_K;
        }
        return Math.min(topK, MAX_TOP_K);
    }

    private String normalizeDepartmentForLog(String department) {
        String value = Objects.toString(department, "");
        return value.isBlank() ? "未指定" : value.trim();
    }
}
