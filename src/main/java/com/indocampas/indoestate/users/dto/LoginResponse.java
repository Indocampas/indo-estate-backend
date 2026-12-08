package com.indocampas.indoestate.users.dto;

import com.indocampas.indoestate.users.model.UserRole;

public record LoginResponse(
        String id, String fullName, String email, String mobile, UserRole role,
        String accessToken, String tokenType, long expiresIn, String message) {}
