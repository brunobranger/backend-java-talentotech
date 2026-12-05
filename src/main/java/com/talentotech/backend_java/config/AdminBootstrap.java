package com.talentotech.backend_java.config;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.talentotech.backend_java.model.Role;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.repository.UserRepository;
import com.talentotech.backend_java.security.AdminBootstrapProperties;

/**
 * Crea el primer usuario ADMIN a partir de las variables de entorno
 * APP_ADMIN_EMAIL y APP_ADMIN_PASSWORD. Es idempotente: si el usuario ya
 * existe, no lo modifica.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminBootstrapProperties properties;

    public AdminBootstrap(UserRepository userRepository, PasswordEncoder passwordEncoder,
            AdminBootstrapProperties properties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        boolean hasEmail = StringUtils.hasText(properties.email());
        boolean hasPassword = StringUtils.hasText(properties.password());

        if (!hasEmail && !hasPassword) {
            return;
        }
        if (!hasEmail || !hasPassword) {
            log.warn("Admin bootstrap skipped: configure both app.admin.email and app.admin.password");
            return;
        }

        String email = properties.email().trim().toLowerCase(Locale.ROOT);
        if (properties.password().length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException(
                    "app.admin.password must have at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.info("Admin bootstrap skipped: user {} already exists", email);
            return;
        }

        userRepository.save(new User(email, passwordEncoder.encode(properties.password()), Role.ADMIN));
        log.info("Admin user {} created", email);
    }
}
