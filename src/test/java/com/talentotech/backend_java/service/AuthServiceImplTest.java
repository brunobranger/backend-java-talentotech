package com.talentotech.backend_java.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.talentotech.backend_java.dto.LoginRequest;
import com.talentotech.backend_java.dto.RegisterRequest;
import com.talentotech.backend_java.model.Role;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.repository.UserRepository;
import com.talentotech.backend_java.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserService userService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private CartService cartService;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void registerMergesGuestCartAndReturnsToken() {
        User user = user(1L, "a@b.com");
        when(userService.register("a@b.com", "password-123")).thenReturn(user);
        when(jwtService.generate(user)).thenReturn("token");

        AuthResult result = authService.register(
                new RegisterRequest("a@b.com", "password-123"), "guest-token");

        assertEquals("token", result.token());
        assertEquals(user, result.user());
        verify(cartService).mergeGuestCart(user, "guest-token");
    }

    @Test
    void registerWithoutGuestCartDoesNotMerge() {
        User user = user(1L, "a@b.com");
        when(userService.register("a@b.com", "password-123")).thenReturn(user);
        when(jwtService.generate(user)).thenReturn("token");

        authService.register(new RegisterRequest("a@b.com", "password-123"), null);

        verify(cartService, never()).mergeGuestCart(user, null);
    }

    @Test
    void loginNormalizesEmailAndMergesGuestCart() {
        User user = user(1L, "a@b.com");
        when(userRepository.findByEmailIgnoreCase("a@b.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret", "hash")).thenReturn(true);
        when(jwtService.generate(user)).thenReturn("token");

        AuthResult result = authService.login(new LoginRequest(" A@B.com ", "secret"), "guest-token");

        assertEquals("token", result.token());
        verify(cartService).mergeGuestCart(user, "guest-token");
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = user(1L, "a@b.com");
        when(userRepository.findByEmailIgnoreCase("a@b.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        assertThrows(BadCredentialsException.class,
                () -> authService.login(new LoginRequest("a@b.com", "wrong"), null));
        verify(jwtService, never()).generate(user);
    }

    @Test
    void loginRejectsUnknownEmail() {
        when(userRepository.findByEmailIgnoreCase("missing@b.com")).thenReturn(Optional.empty());

        assertThrows(BadCredentialsException.class,
                () -> authService.login(new LoginRequest("missing@b.com", "secret"), null));
    }

    private User user(Long id, String email) {
        User user = new User(email, "hash", Role.CUSTOMER);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
