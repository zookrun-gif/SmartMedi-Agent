package com.medimind.agent.biz.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "medimind.booking")
public class BookingProperties {

    private int holdTtlMinutes = 5;
    private int lockWaitSeconds = 3;
    private int lockLeaseSeconds = 10;
}
