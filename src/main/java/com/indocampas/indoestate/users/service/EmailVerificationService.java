package com.indocampas.indoestate.users.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.users.dto.RegisterRequest;
import com.indocampas.indoestate.users.dto.RegisterResponse;
import com.indocampas.indoestate.users.model.PendingRegistration;
import com.indocampas.indoestate.users.model.User;
import com.indocampas.indoestate.users.model.UserRole;
import com.indocampas.indoestate.users.repository.PendingRegistrationRepository;
import com.indocampas.indoestate.users.repository.UserRepository;

@Service
public class EmailVerificationService {

    private final PendingRegistrationRepository pendingRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final JavaMailSender mailSender;

    private final SecureRandom random = new SecureRandom();

    @Value("${app.mail.from}")
    private String mailFrom;

    @Value("${app.email.otp-expiry-minutes:10}")
    private long expiryMinutes;

    @Value("${app.email.otp-resend-seconds:60}")
    private long resendSeconds;

    @Value("${app.email.otp-max-attempts:5}")
    private int maxAttempts;

    public EmailVerificationService(
            PendingRegistrationRepository pendingRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            JavaMailSender mailSender) {

        this.pendingRepository = pendingRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.mailSender = mailSender;
    }

    public void startRegistration(RegisterRequest request) {

        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        String mobile = request.getMobile() == null
                ? null
                : request.getMobile().trim();

        if (mobile != null && mobile.isEmpty()) {
            mobile = null;
        }

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Email already registered.");
        }

        if (mobile != null && userRepository.existsByMobile(mobile)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Mobile number already registered.");
        }

        UserRole role = request.getRole() == null
                ? UserRole.BUYER
                : request.getRole();

        if (role == UserRole.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Admin registration is not allowed.");
        }

        PendingRegistration pending = pendingRepository.findById(email).orElseGet(PendingRegistration::new);

        if (pending.getLastSentAt() != null &&
                pending.getLastSentAt().plusSeconds(resendSeconds).isAfter(Instant.now())) {

            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Please wait before requesting another OTP.");
        }

        pending.setEmail(email);
        pending.setFullName(request.getFullName().trim());
        pending.setMobile(mobile);
        pending.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        pending.setRole(role);

        sendNewOtp(pending);
    }

    public void resendOtp(String email) {

        email = normalize(email);

        PendingRegistration pending = pendingRepository.findById(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Registration request not found. Please sign up again."));

        if (pending.getLastSentAt() != null &&
                pending.getLastSentAt().plusSeconds(resendSeconds).isAfter(Instant.now())) {

            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Please wait before requesting another OTP.");
        }

        sendNewOtp(pending);
    }

    private void sendNewOtp(PendingRegistration pending) {

        String otp = String.format("%06d", random.nextInt(1_000_000));

        pending.setOtpHash(hash(otp));
        pending.setExpiresAt(Instant.now().plus(expiryMinutes, ChronoUnit.MINUTES));
        pending.setLastSentAt(Instant.now());
        pending.setAttempts(0);

        pendingRepository.save(pending);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(pending.getEmail());
        message.setSubject("Verify your IndoEstate email address");

        message.setText(
                "Hello " + pending.getFullName() + ",\n\n" +
                        "Your IndoEstate verification code is: " + otp + "\n\n" +
                        "This code expires in " + expiryMinutes + " minutes.\n" +
                        "Do not share this code with anyone.\n\n" +
                        "Regards,\nIndoEstate Team");

        try {
            mailSender.send(message);
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to send verification email. Please try again.");
        }
    }

    public RegisterResponse verify(String email, String otp) {

        email = normalize(email);

        PendingRegistration pending = pendingRepository.findById(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Registration request not found."));

        if (pending.getExpiresAt() == null ||
                pending.getExpiresAt().isBefore(Instant.now())) {

            pendingRepository.delete(pending);

            throw new ResponseStatusException(
                    HttpStatus.GONE, "OTP expired. Please register again.");
        }

        if (pending.getAttempts() >= maxAttempts) {
            pendingRepository.delete(pending);

            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Maximum OTP attempts reached. Please register again.");
        }

        if (!MessageDigest.isEqual(
                hash(otp).getBytes(StandardCharsets.UTF_8),
                pending.getOtpHash().getBytes(StandardCharsets.UTF_8))) {

            pending.setAttempts(pending.getAttempts() + 1);
            pendingRepository.save(pending);

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Incorrect verification code.");
        }

        if (userRepository.existsByEmail(email)) {
            pendingRepository.delete(pending);

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Email already registered.");
        }

        if (pending.getMobile() != null &&
                userRepository.existsByMobile(pending.getMobile())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Mobile number already registered.");
        }

        Instant now = Instant.now();

        User user = new User();
        user.setFullName(pending.getFullName());
        user.setEmail(pending.getEmail());
        user.setMobile(pending.getMobile());
        user.setPassword(pending.getPasswordHash());
        user.setRole(pending.getRole());
        user.setActive(true);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        User saved = userRepository.save(user);

        pendingRepository.delete(pending);

        JwtTokenService.Token token = jwtTokenService.issue(saved);

        return new RegisterResponse(
                saved.getId(),
                saved.getFullName(),
                saved.getEmail(),
                saved.getMobile(),
                saved.getRole(),
                saved.getCreatedAt(),
                token.accessToken(),
                "Bearer",
                token.expiresIn(),
                "Email verified. Registration successful.");
    }

    private String normalize(String email) {
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Email is required.");
        }

        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to process verification code.");
        }
    }
}
