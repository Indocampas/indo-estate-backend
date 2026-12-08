package com.indocampas.indoestate.users.dto;

import java.time.Instant;
import com.indocampas.indoestate.users.model.UserRole;

public record RegisterResponse(
        String id, String fullName, String email, String mobile, UserRole role,
        Instant createdAt, String accessToken, String tokenType, long expiresIn, String message) {}
