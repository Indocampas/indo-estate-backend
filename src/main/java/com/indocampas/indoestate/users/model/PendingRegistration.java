package com.indocampas.indoestate.users.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Document(collection = "pending_email_registrations")
public class PendingRegistration {

    @Id
    private String email;

    private String fullName;
    private String mobile;
    private String passwordHash;
    private UserRole role;

    private String otpHash;
    private Instant expiresAt;
    private Instant lastSentAt;

    private int attempts;
}
