package com.ltm.Infravault.dto;

import com.ltm.Infravault.enums.*;
import com.ltm.Infravault.model.*;

import java.time.Instant;

public record UserResponse(
        String id,
        String fullName,
        String email,
        Role role,
        boolean enabled,
        Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }
}