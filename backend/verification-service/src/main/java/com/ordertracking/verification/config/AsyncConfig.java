package com.ordertracking.verification.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/*
 * Document verification (OCR + registry checks) is slow, so it runs
 * in the background on a dedicated thread pool after an application
 * is submitted.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    public static final String DOCUMENT_VERIFICATION_EXECUTOR = "documentVerificationExecutor";

    @Bean(name = DOCUMENT_VERIFICATION_EXECUTOR)
    public ThreadPoolTaskExecutor documentVerificationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("doc-verify-");
        return executor;
    }
}
