package com.project.warehouse.shared.config;

import com.project.warehouse.alert.domain.Alert;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;

@Configuration
public class ThreadPoolConfig {

    @Bean
    public BlockingQueue<Alert> alertQueue() {
        return new LinkedBlockingQueue<>(1000);
    }

    @Bean
    public Set<String> alertInFlightKeys() {
        return ConcurrentHashMap.newKeySet();
    }
}
