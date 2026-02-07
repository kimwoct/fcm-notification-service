package com.octopus.fcm.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
@ConfigurationProperties(prefix = "fcm.topic")
@Data
public class FcmTopicConfig {
    
    private String admin;
    private String user;
    private Prefix prefix;
    private Job job;
    private Map<String, String> adminTopics;

    @Data
    public static class Prefix {
        private String admin;
        private String job;
    }

    @Data
    public static class Job {
        private Boolean enabled;
    }

    public String getAdminTopicPrefix() {
        return prefix != null && prefix.getAdmin() != null ? prefix.getAdmin() : "admin";
    }

    public String getJobTopicPrefix() {
        return prefix != null && prefix.getJob() != null ? prefix.getJob() : "job";
    }

    public boolean isJobTopicEnabled() {
        return job != null && job.getEnabled() != null && job.getEnabled();
    }
}
