package com.medimind.agent.biz.service;

import com.medimind.agent.ai.rag.DoctorVectorRepository;
import com.medimind.agent.biz.dto.DoctorVectorImportResult;
import com.medimind.agent.biz.dto.SearchDoctorsReq;
import com.medimind.agent.biz.entity.Doctor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DoctorRagService {

    private static final Logger log = LoggerFactory.getLogger(DoctorRagService.class);

    private final DoctorVectorRepository doctorVectorRepository;

    public DoctorRagService(DoctorVectorRepository doctorVectorRepository) {
        this.doctorVectorRepository = doctorVectorRepository;
    }

    public DoctorVectorImportResult importAllDoctors() {
        doctorVectorRepository.importAllDoctors();
        log.info("医生向量库全量导入任务执行完成");
        return new DoctorVectorImportResult(true, "医生向量库导入完成");
    }

    public List<Doctor> searchTopDoctors(SearchDoctorsReq req) {
        Integer requestTopK = req.topK();
        int topK = requestTopK == null ? 5 : requestTopK.intValue();
        return doctorVectorRepository.searchTopDoctors(req.userQuery(), topK, req.department());
    }

    public List<Doctor> searchTopDoctors(String userQuery, int topK) {
        return doctorVectorRepository.searchTopDoctors(userQuery, topK);
    }
}
