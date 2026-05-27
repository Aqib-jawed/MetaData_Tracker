package com.metatracker.service.impl;

import com.metatracker.dto.auth.AuthResponse;
import com.metatracker.dto.auth.LoginRequest;
import com.metatracker.dto.auth.RegisterRequest;
import com.metatracker.entity.AppUser;
import com.metatracker.entity.UserRole;
import com.metatracker.exception.DuplicateUserException;
import com.metatracker.repository.AppUserRepository;
import com.metatracker.security.JwtService;
import com.metatracker.service.AuthService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    /**
     * Creates an authentication service.
     *
     * @param appUserRepository user repository
     * @param passwordEncoder password encoder
     * @param authenticationManager authentication manager
     * @param jwtService JWT service
     */
    public AuthServiceImpl(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    /**
     * Registers a new application user.
     *
     * @param request registration request
     * @return authentication response with JWT
     */
    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (appUserRepository.existsByUsername(request.username())) {
            throw new DuplicateUserException("Username already exists");
        }
        if (appUserRepository.existsByEmail(request.email())) {
            throw new DuplicateUserException("Email already exists");
        }
        AppUser user = AppUser.builder()
                .username(request.username())
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(UserRole.USER)
                .build();
        AppUser saved = appUserRepository.save(user);
        return response(saved);
    }

    /**
     * Authenticates a user and returns a JWT.
     *
     * @param request login request
     * @return authentication response with JWT
     */
    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        AppUser user = appUserRepository.findByUsername(request.username())
                .orElseThrow(() -> new org.springframework.security.core.userdetails.UsernameNotFoundException("User not found"));
        return response(user);
    }

    private AuthResponse response(AppUser user) {
        return new AuthResponse(jwtService.generateToken(user), "Bearer", jwtService.expirationMs(), user.getUsername(), user.getRole().name());
    }
}
