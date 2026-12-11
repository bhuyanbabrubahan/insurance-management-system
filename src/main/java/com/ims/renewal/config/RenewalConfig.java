package com.ims.renewal.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RenewalConfig {

    @Bean
    public Clock renewalClock() {
        return Clock.system(ZoneId.of("Asia/Kolkata"));
    }
}