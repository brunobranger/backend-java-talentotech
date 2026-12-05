package com.talentotech.backend_java.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import com.resend.Resend;
import com.resend.services.emails.Emails;
import com.talentotech.backend_java.service.EmailSender;

/**
 * Configura el cliente de Resend. Si el email está deshabilitado o no hay API
 * key, registra un sender que no hace nada para que la aplicación arranque
 * igual y los tests no dependan de un servicio externo.
 */
@Configuration
@EnableConfigurationProperties(MailProperties.class)
public class MailConfig {

    private static final Logger log = LoggerFactory.getLogger(MailConfig.class);

    @Bean
    public EmailSender emailSender(MailProperties properties) {
        if (!properties.enabled() || !StringUtils.hasText(properties.apiKey())) {
            log.info("Email transaccional deshabilitado (APP_MAIL_ENABLED=false o sin RESEND_API_KEY)");
            return request -> {
                // Sin configuración: no se envía nada.
            };
        }
        log.info("Email transaccional habilitado con remitente {}", properties.from());
        Emails emails = new Resend(properties.apiKey()).emails();
        return emails::send;
    }
}
