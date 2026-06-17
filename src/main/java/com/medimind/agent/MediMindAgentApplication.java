package com.medimind.agent;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.medimind.agent.biz.mapper")
public class MediMindAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(MediMindAgentApplication.class, args);
    }
}
