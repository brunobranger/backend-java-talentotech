package com.talentotech.backend_java.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración opcional para crear el primer usuario ADMIN al arrancar.
 * Si ambas propiedades están vacías, el bootstrap no hace nada.
 */
@ConfigurationProperties(prefix = "app.admin")
public record AdminBootstrapProperties(String email, String password) {
}
