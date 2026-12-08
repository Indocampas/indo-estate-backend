package com.indocampas.indoestate.otp.controller;

import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.otp.service.OtpService;
import com.indocampas.indoestate.otp.service.OtpService.Purpose;
import com.indocampas.indoestate.users.repository.UserRepository;
import com.indocampas.indoestate.users.service.UserService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/v1/auth")
public class EmailOtpController {

    private final OtpService otp;
    private final UserRepository users;
    private final UserService userService;

    public EmailOtpController(OtpService otp, UserRepository users, UserService userService) {
        this.otp = otp;
        this.users = users;
        this.userService = userService;
    }

    public record SendRequest(@NotBlank @Email String email) {
    }

    public record ResetRequest(
            @NotBlank @Email String email,
            @NotBlank @Pattern(regexp = "^\\d{6}$", message = "Enter the 6-digit code") String code,
            @NotBlank @Size(min = 8, max = 72, message = "Password must contain 8 to 72 characters") String newPassword) {
    }

    private static String norm(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    @PostMapping("/email-otp/send")
    public Map<String, Object> sendRegisterOtp(@Valid @RequestBody SendRequest request) {
        String email = norm(request.email());
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        otp.send(email, Purpose.REGISTER);
        return Map.of("message", "Verification code sent to " + email, "resendSeconds", otp.resendSeconds());
    }

    @PostMapping("/forgot-password")
    public Map<String, Object> forgotPassword(@Valid @RequestBody SendRequest request) {
        String email = norm(request.email());
        users.findByEmail(email).filter(u -> u.isActive()).ifPresent(u -> otp.send(email, Purpose.RESET));
        return Map.of("message", "If this email is registered, a reset code has been sent.",
                "resendSeconds", otp.resendSeconds());
    }

    @PostMapping("/reset-password")
    public Map<String, String> resetPassword(@Valid @RequestBody ResetRequest request) {
        userService.resetPassword(norm(request.email()), request.code(), request.newPassword());
        return Map.of("message", "Password updated. You can log in now.");
    }
}
