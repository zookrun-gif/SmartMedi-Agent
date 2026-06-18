package com.medimind.agent.integration.doctor.controller;

import com.medimind.agent.biz.dto.DoctorVectorImportResult;
import com.medimind.agent.biz.dto.SearchDoctorsReq;
import com.medimind.agent.biz.entity.Doctor;
import com.medimind.agent.biz.service.DoctorRagService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/doctor/vector")
public class DoctorRagController {

    private static final Logger log = LoggerFactory.getLogger(DoctorRagController.class);

    private final DoctorRagService doctorRagService;

    public DoctorRagController(DoctorRagService doctorRagService) {
        this.doctorRagService = doctorRagService;
    }

    @PostMapping("/import")
    public DoctorVectorImportResult importAllDoctors() {
        log.info("收到医生向量全量导入请求");
        return doctorRagService.importAllDoctors();
    }

    @PostMapping("/search")
    public List<Doctor> searchTopDoctors(@Valid @RequestBody SearchDoctorsReq req) {
        log.info("收到医生向量检索请求，查询={}，返回数量={}，科室过滤={}",
                req.userQuery(), req.topK(), req.department());
        return doctorRagService.searchTopDoctors(req);
    }
}
