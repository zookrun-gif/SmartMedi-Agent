package com.medimind.agent.integration.user.controller;

import com.medimind.agent.biz.dto.LoginReq;
import com.medimind.agent.biz.dto.LoginResult;
import com.medimind.agent.biz.service.UserLoginService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
public class UserLoginController {

    private final UserLoginService userLoginService;

    public UserLoginController(UserLoginService userLoginService) {
        this.userLoginService = userLoginService;
    }

    @PostMapping("/login")
    public LoginResult login(@Valid @RequestBody LoginReq req) {
        return userLoginService.login(req);
    }
}
