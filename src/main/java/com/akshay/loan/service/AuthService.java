package com.akshay.loan.service;

import com.akshay.loan.dto.AuthDTOs;
import com.akshay.loan.entity.User;
import com.akshay.loan.enums.Role;
import com.akshay.loan.exception.LoanException;
import com.akshay.loan.repository.UserRepository;
import com.akshay.loan.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthDTOs.AuthResponse register(AuthDTOs.RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new LoanException("Email already registered: " + request.getEmail(),
                    HttpStatus.CONFLICT);
        }

        Role role = request.getRole() != null ? request.getRole() : Role.ROLE_APPLICANT;

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .build();

        userRepository.save(user);
        log.info("Registered new user: {} with role: {}", user.getEmail(), user.getRole());

        String token = jwtUtil.generateToken(user);
        return buildAuthResponse(user, token);
    }

    public AuthDTOs.AuthResponse login(AuthDTOs.LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new LoanException("User not found", HttpStatus.NOT_FOUND));

        String token = jwtUtil.generateToken(user);
        log.info("Login successful for: {}", user.getEmail());
        return buildAuthResponse(user, token);
    }

    private AuthDTOs.AuthResponse buildAuthResponse(User user, String token) {
        return AuthDTOs.AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(user.getRole().name())
                .expiresInMs(jwtUtil.getExpirationMs())
                .build();
    }
}
