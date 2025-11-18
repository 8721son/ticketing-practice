package com.freegrow.ticketingpractice.config;

import com.freegrow.ticketingpractice.service.QueueService;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
public class SchedulerConfig {
    private final QueueService queueService;

    public SchedulerConfig(QueueService queueService) {
        this.queueService = queueService;
    }

    /**
     * 10초마다 만료된 세션 정리
     */
    @Scheduled(fixedRate = 10000)
    public void cleanupExpiredSessions() {
        queueService.cleanupExpiredSessions();
    }
}