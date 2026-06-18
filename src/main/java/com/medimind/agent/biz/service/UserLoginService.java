package com.medimind.agent.biz.service;

import com.medimind.agent.biz.dto.LoginReq;
import com.medimind.agent.biz.dto.LoginResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class UserLoginService {

    private static final Logger log = LoggerFactory.getLogger(UserLoginService.class);

    public LoginResult login(LoginReq req) {
        String openId = req.openId().trim();
        String patientName = req.patientName().trim();
        String patientPhone = req.patientPhone() == null ? "" : req.patientPhone().trim();
        log.info("用户登录成功，用户OpenID={}，就诊人={}", openId, patientName);
        return new LoginResult(true, openId, patientName, patientPhone, "登录成功");
    }
}
