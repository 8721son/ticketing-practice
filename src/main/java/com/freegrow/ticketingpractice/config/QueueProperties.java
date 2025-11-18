package com.freegrow.ticketingpractice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "queue")
public class QueueProperties {
    private int maxActiveUsers = 100;
    private int sessionTimeout = 600;

    public int getMaxActiveUsers() {
        return maxActiveUsers;
    }

    public void setMaxActiveUsers(int maxActiveUsers) {
        this.maxActiveUsers = maxActiveUsers;
    }

    public int getSessionTimeout() {
        return sessionTimeout;
    }

    public void setSessionTimeout(int sessionTimeout) {
        this.sessionTimeout = sessionTimeout;
    }
}