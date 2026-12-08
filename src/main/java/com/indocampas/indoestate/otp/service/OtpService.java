package com.indocampas.indoestate.otp.service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.otp.models.EmailOtp;
import com.indocampas.indoestate.otp.repository.EmailOtpRepository;

@Service
public class OtpService {

    public enum Purpose {
        REGISTER("Verify your email to create your account"),
        RESET("Use this code to reset your password");

        final String heading;

        Purpose(String heading) {
            this.heading = heading;
        }
    }

    private static final SecureRandom RANDOM = new SecureRandom();

    private final EmailOtpRepository repo;
    private final MailService mail;
    private final PasswordEncoder encoder;
    private final int ttlMinutes;
    private final int maxAttempts;
    private final int resendSeconds;
    private final int maxPerHour;

    public OtpService(EmailOtpRepository repo, MailService mail, PasswordEncoder encoder,
            @Value("${app.otp.ttl-minutes:10}") int ttlMinutes,
            @Value("${app.otp.max-attempts:5}") int maxAttempts,
            @Value("${app.otp.resend-seconds:60}") int resendSeconds,
            @Value("${app.otp.max-per-hour:5}") int maxPerHour) {
        this.repo = repo;
        this.mail = mail;
        this.encoder = encoder;
        this.ttlMinutes = ttlMinutes;
        this.maxAttempts = maxAttempts;
        this.resendSeconds = resendSeconds;
        this.maxPerHour = maxPerHour;
    }

    public int resendSeconds() {
        return resendSeconds;
    }

    public void send(String email, Purpose purpose) {
        String id = purpose.name() + ":" + email;
        Instant now = Instant.now();
        EmailOtp otp = repo.findById(id).orElseGet(() -> {
            EmailOtp o = new EmailOtp();
            o.setId(id);
            o.setEmail(email);
            o.setPurpose(purpose.name());
            return o;
        });

        if (otp.getLastSentAt() != null) {
            long wait = resendSeconds - Duration.between(otp.getLastSentAt(), now).getSeconds();
            if (wait > 0) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Please wait " + wait + " seconds before requesting another code.");
            }
        }
        if (otp.getWindowStart() == null || otp.getWindowStart().plus(Duration.ofHours(1)).isBefore(now)) {
            otp.setWindowStart(now);
            otp.setSentInWindow(0);
        }
        if (otp.getSentInWindow() >= maxPerHour) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many codes requested. Please try again in an hour.");
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        mail.sendOtp(email, code, purpose.heading, ttlMinutes);

        otp.setCodeHash(encoder.encode(code));
        otp.setExpiresAt(now.plus(Duration.ofMinutes(ttlMinutes)));
        otp.setAttempts(0);
        otp.setSentInWindow(otp.getSentInWindow() + 1);
        otp.setLastSentAt(now);
        repo.save(otp);
    }

    public void verify(String email, Purpose purpose, String code) {
        String id = purpose.name() + ":" + email;
        EmailOtp otp = repo.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "No code was requested for this email. Request a new code."));
        Instant now = Instant.now();
        if (otp.getExpiresAt() == null || otp.getExpiresAt().isBefore(now)) {
            repo.deleteById(id);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "This code has expired. Request a new code.");
        }
        if (otp.getAttempts() >= maxAttempts) {
            repo.deleteById(id);
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many wrong attempts. Request a new code.");
        }
        if (code == null || !encoder.matches(code.trim(), otp.getCodeHash())) {
            otp.setAttempts(otp.getAttempts() + 1);
            repo.save(otp);
            int left = Math.max(0, maxAttempts - otp.getAttempts());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Incorrect code. " + left + " attempt" + (left == 1 ? "" : "s") + " left.");
        }
        repo.deleteById(id);
    }
}
