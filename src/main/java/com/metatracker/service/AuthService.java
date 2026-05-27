package com.metatracker.service;

import com.metatracker.dto.auth.AuthResponse;
import com.metatracker.dto.auth.LoginRequest;
import com.metatracker.dto.auth.RegisterRequest;

public interface AuthService {

    /**
     * Registers a new application user.
     *
     * @param request registration request
     * @return authentication response with JWT
     */
    AuthResponse register(RegisterRequest request);

    /**
     * Authenticates a user and returns a JWT.
     *
     * @param request login request
     * @return authentication response with JWT
     */
    AuthResponse login(LoginRequest request);
}
