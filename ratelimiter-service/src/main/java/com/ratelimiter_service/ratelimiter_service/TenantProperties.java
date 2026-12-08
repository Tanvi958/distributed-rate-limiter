package com.ratelimiter_service.ratelimiter_service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "ratelimiter")
public class TenantProperties {

    private Map<String, Tenant> tenants = new HashMap<>();

    public Map<String, Tenant> getTenants() {
        return tenants;
    }

    public void setTenants(Map<String, Tenant> tenants) {
        this.tenants = tenants;
    }

    public static class Tenant {
        private String algorithm = "token-bucket";
        private int limit = 100;
        private int windowSeconds = 60;
        private String failureMode = "open";

        public String getAlgorithm() {
            return algorithm;
        }

        public void setAlgorithm(String algorithm) {
            this.algorithm = algorithm;
        }

        public int getLimit() {
            return limit;
        }

        public void setLimit(int limit) {
            this.limit = limit;
        }

        public int getWindowSeconds() {
            return windowSeconds;
        }

        public void setWindowSeconds(int windowSeconds) {
            this.windowSeconds = windowSeconds;
        }

        public String getFailureMode() {
            return failureMode;
        }

        public void setFailureMode(String failureMode) {
            this.failureMode = failureMode;
        }
    }
}
