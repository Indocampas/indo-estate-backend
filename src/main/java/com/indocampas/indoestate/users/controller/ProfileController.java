package com.indocampas.indoestate.users.controller;

import com.indocampas.indoestate.notifications.NotificationService;
import com.indocampas.indoestate.users.dto.LoginResponse;
import com.indocampas.indoestate.users.model.User;
import com.indocampas.indoestate.users.model.UserRole;
import com.indocampas.indoestate.users.service.UserService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth/me")
public class ProfileController {

    private final UserService userService;
    private final NotificationService notifications;

    public ProfileController(UserService userService, NotificationService notifications) {
        this.userService = userService;
        this.notifications = notifications;
    }

    public record ProfileRequest(
            @NotBlank @Size(min = 2, max = 100) String fullName,
            @Pattern(regexp = "^$|^[6-9]\\d{9}$",
                    message = "Enter a valid 10-digit mobile number") String mobile) {}

    public record ProfileResponse(
            String id, String fullName, String email, String mobile, UserRole role) {}

    @GetMapping
    public ProfileResponse get(@AuthenticationPrincipal Jwt jwt) {
        User u = userService.getProfile(jwt.getSubject());
        return new ProfileResponse(u.getId(), u.getFullName(), u.getEmail(),
                u.getMobile(), u.getRole());
    }

    @PutMapping
    public ResponseEntity<LoginResponse> update(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ProfileRequest request) {

        LoginResponse res = userService.updateProfile(
                jwt.getSubject(), request.fullName(), request.mobile());

        notifications.toAdmins("USER", "User updated profile",
                res.fullName() + " updated their profile details.", res.id());

        return ResponseEntity.ok(res);
    }
}