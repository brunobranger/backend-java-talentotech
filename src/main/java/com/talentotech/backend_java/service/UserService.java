package com.talentotech.backend_java.service;

import java.util.Optional;

import com.talentotech.backend_java.model.User;

public interface UserService {

    User register(String email, String rawPassword);

    User getById(Long id);

    Optional<User> findByEmail(String email);
}
