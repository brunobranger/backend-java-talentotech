package com.talentotech.backend_java.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.talentotech.backend_java.model.Role;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.repository.UserRepository;
import com.talentotech.backend_java.security.AdminBootstrapProperties;

class AdminBootstrapTest {

    @Test
    void createsAdminWhenConfiguredAndMissing() {
        UserRepository repository = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(repository.existsByEmailIgnoreCase("admin@test.com")).thenReturn(false);
        when(encoder.encode("AdminPass123")).thenReturn("hash");

        AdminBootstrap bootstrap = new AdminBootstrap(repository, encoder,
                new AdminBootstrapProperties(" Admin@Test.com ", "AdminPass123"));

        bootstrap.run(null);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repository).save(captor.capture());
        User saved = captor.getValue();
        assertEquals("admin@test.com", saved.getEmail());
        assertEquals("hash", saved.getPasswordHash());
        assertEquals(Role.ADMIN, saved.getRole());
    }

    @Test
    void skipsWhenUserAlreadyExists() {
        UserRepository repository = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(repository.existsByEmailIgnoreCase("admin@test.com")).thenReturn(true);

        AdminBootstrap bootstrap = new AdminBootstrap(repository, encoder,
                new AdminBootstrapProperties("admin@test.com", "AdminPass123"));

        bootstrap.run(null);

        verify(repository, never()).save(any(User.class));
    }

    @Test
    void skipsWhenNoConfigurationIsPresent() {
        UserRepository repository = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);

        AdminBootstrap bootstrap = new AdminBootstrap(repository, encoder,
                new AdminBootstrapProperties(null, null));

        bootstrap.run(null);

        verify(repository, never()).existsByEmailIgnoreCase(any());
        verify(repository, never()).save(any(User.class));
    }

    @Test
    void skipsWhenOnlyEmailIsConfigured() {
        UserRepository repository = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);

        AdminBootstrap bootstrap = new AdminBootstrap(repository, encoder,
                new AdminBootstrapProperties("admin@test.com", " "));

        bootstrap.run(null);

        verify(repository, never()).save(any(User.class));
    }

    @Test
    void skipsWhenOnlyPasswordIsConfigured() {
        UserRepository repository = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);

        AdminBootstrap bootstrap = new AdminBootstrap(repository, encoder,
                new AdminBootstrapProperties("", "AdminPass123"));

        bootstrap.run(null);

        verify(repository, never()).save(any(User.class));
    }

    @Test
    void rejectsPasswordShorterThanEightCharacters() {
        UserRepository repository = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);

        AdminBootstrap bootstrap = new AdminBootstrap(repository, encoder,
                new AdminBootstrapProperties("admin@test.com", "short"));

        assertThrows(IllegalStateException.class, () -> bootstrap.run(null));
        verify(repository, never()).save(any(User.class));
    }
}
