package com.talentotech.backend_java.service;

import java.util.Locale;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.talentotech.backend_java.dto.LoginRequest;
import com.talentotech.backend_java.dto.RegisterRequest;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.repository.UserRepository;
import com.talentotech.backend_java.security.JwtService;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserService userService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CartService cartService;

    public AuthServiceImpl(UserService userService, UserRepository userRepository,
            PasswordEncoder passwordEncoder, JwtService jwtService, CartService cartService) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.cartService = cartService;
    }

    @Override
    @Transactional
    public AuthResult register(RegisterRequest request, String guestCartToken) {
        User user = userService.register(request.email(), request.password());
        mergeGuestCart(user, guestCartToken);
        return new AuthResult(user, jwtService.generate(user));
    }

    @Override
    @Transactional
    public AuthResult login(LoginRequest request, String guestCartToken) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        mergeGuestCart(user, guestCartToken);
        return new AuthResult(user, jwtService.generate(user));
    }

    private void mergeGuestCart(User user, String guestCartToken) {
        if (guestCartToken != null && !guestCartToken.isBlank()) {
            cartService.mergeGuestCart(user, guestCartToken);
        }
    }
}
