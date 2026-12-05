package com.talentotech.backend_java.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security.jwt")
public record JwtProperties(String secret, String issuer, Duration expiration) {

    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("app.security.jwt.secret must have at least 32 bytes");
        }
        if (issuer == null || issuer.isBlank()) {
            issuer = "backend-java";
        }
        if (expiration == null) {
            expiration = Duration.ofHours(24);
        }
    }
}
