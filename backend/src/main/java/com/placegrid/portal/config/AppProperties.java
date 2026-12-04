package com.placegrid.portal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Jwt jwt,
        Storage storage,
        Cors cors,
        boolean seedDemoData
) {
    public record Jwt(String secret, long expirationMs) {}
    public record Storage(String resumeDir) {}
    public record Cors(List<String> allowedOrigins) {}
}
