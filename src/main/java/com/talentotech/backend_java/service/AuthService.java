package com.talentotech.backend_java.service;

import com.talentotech.backend_java.dto.LoginRequest;
import com.talentotech.backend_java.dto.RegisterRequest;

public interface AuthService {

    AuthResult register(RegisterRequest request, String guestCartToken);

    AuthResult login(LoginRequest request, String guestCartToken);
}
