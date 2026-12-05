package com.talentotech.backend_java.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.talentotech.backend_java.config.CartArgumentResolver;
import com.talentotech.backend_java.config.CurrentUser;
import com.talentotech.backend_java.dto.AuthResponse;
import com.talentotech.backend_java.dto.LoginRequest;
import com.talentotech.backend_java.dto.RegisterRequest;
import com.talentotech.backend_java.dto.UserResponse;
import com.talentotech.backend_java.model.User;
import com.talentotech.backend_java.security.JwtService;
import com.talentotech.backend_java.service.AuthResult;
import com.talentotech.backend_java.service.AuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@Validated
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;

    public AuthController(AuthService authService, JwtService jwtService) {
        this.authService = authService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request,
            @RequestHeader(value = CartArgumentResolver.CART_TOKEN_HEADER, required = false) String cartToken) {
        AuthResult result = authService.register(request, cartToken);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(result));
    }

    @PostMapping("/login")
    public AuthResponse login(
            @Valid @RequestBody LoginRequest request,
            @RequestHeader(value = CartArgumentResolver.CART_TOKEN_HEADER, required = false) String cartToken) {
        return toResponse(authService.login(request, cartToken));
    }

    @GetMapping("/me")
    public UserResponse me(@CurrentUser User user) {
        if (user == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        return UserResponse.from(user);
    }

    private AuthResponse toResponse(AuthResult result) {
        return new AuthResponse(
                result.token(),
                "Bearer",
                jwtService.expiresInSeconds(),
                UserResponse.from(result.user()));
    }
}
