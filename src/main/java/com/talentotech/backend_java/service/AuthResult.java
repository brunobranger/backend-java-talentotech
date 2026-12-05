package com.talentotech.backend_java.service;

import com.talentotech.backend_java.model.User;

public record AuthResult(User user, String token) {
}
