package com.indocampas.indoestate.otp.models;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Document(collection = "email_otps")
@Getter
@Setter
@NoArgsConstructor
public class EmailOtp {
    @Id
    private String id;
    private String email;
    private String purpose;
    private String codeHash;
    @Indexed(expireAfterSeconds = 0)
    private Instant expiresAt;
    private int attempts;
    private int sentInWindow;
    private Instant windowStart;
    private Instant lastSentAt;
}
