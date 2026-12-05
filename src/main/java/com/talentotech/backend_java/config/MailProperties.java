package com.talentotech.backend_java.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración del envío de emails transaccionales con Resend.
 * Si {@code enabled} es false o falta la API key, el servicio no envía nada.
 */
@ConfigurationProperties(prefix = "app.mail")
public record MailProperties(
        boolean enabled,
        String apiKey,
        String from,
        String fromName,
        String replyTo,
        String storeUrl) {
}
