package com.ltm.Infravault.service;

import com.ltm.Infravault.dto.*;
import com.ltm.Infravault.enums.*;
import com.ltm.Infravault.model.*;
import com.ltm.Infravault.repository.*;
import com.ltm.Infravault.security.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final JwtService jwtService;

    private final String dummyPasswordHash;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;

        this.dummyPasswordHash = passwordEncoder.encode(
                UUID.randomUUID().toString()
        );
    }

    public UserResponse register(RegisterRequest request) {

        validatePasswordBytes(request.password());

        String email = normalizeEmail(request.email());

        String fullName = request.fullName().strip();

        if (fullName.length() < 2) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Full name must contain at least two characters"
            );
        }

        User user = new User(
                null,
                fullName,
                email,
                passwordEncoder.encode(request.password()),
                Role.USER,
                true,
                Instant.now()
        );

        try {

            User savedUser = userRepository.insert(user);

            return UserResponse.from(savedUser);

        } catch (DuplicateKeyException exception) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Registration could not be completed: email already exists"
            );
        }
    }

    public LoginResponse login(LoginRequest request) {

        validatePasswordBytes(request.password());

        String email = normalizeEmail(request.email());

        User user = userRepository
                .findByEmail(email)
                .orElse(null);

        String passwordHash = user == null
                ? dummyPasswordHash
                : user.getPasswordHash();

        boolean passwordMatches = passwordEncoder.matches(
                request.password(),
                passwordHash
        );

        if (user == null
                || !passwordMatches
                || !user.isEnabled()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password"
            );
        }

        String token = jwtService.generateAccessToken(user);

        return new LoginResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                UserResponse.from(user)
        );
    }

    public UserResponse getCurrentUser(String userId) {

        User user = userRepository
                .findById(userId)
                .filter(User::isEnabled)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "User account is unavailable"
                        )
                );

        return UserResponse.from(user);
    }

    private String normalizeEmail(String email) {

        return email.strip().toLowerCase(Locale.ROOT);
    }

    private void validatePasswordBytes(String password) {

        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password exceeds the supported 72-byte limit"
            );
        }
    }
}
