package com.indocampas.indoestate.admin.controller;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import com.indocampas.indoestate.app_settings.dto.AppSettings;
import com.indocampas.indoestate.app_settings.repository.AppSettingsRepository;
import com.indocampas.indoestate.users.model.User;
import com.indocampas.indoestate.users.repository.UserRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminSettingsController {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AppSettingsRepository settings;

    public AdminSettingsController(UserRepository users, PasswordEncoder encoder, AppSettingsRepository settings) {
        this.users = users;
        this.encoder = encoder;
        this.settings = settings;
    }

    public record ProfileRequest(@NotBlank @Size(min = 2, max = 100) String fullName, String mobile) {
    }

    public record PasswordRequest(@NotBlank String currentPassword,
            @NotBlank @Size(min = 12, max = 72, message = "Password must contain 12 to 72 characters") String newPassword) {
    }

    public record SettingsRequest(@Size(max = 150) String organization, @Size(max = 150) String supportEmail,
            @Size(max = 30) String supportPhone, @Size(max = 300) String address,
            @Size(max = 100) String workingHours) {
    }

    @GetMapping("/profile")
    public Map<String, Object> profile(@AuthenticationPrincipal Jwt jwt) {
        return profileOf(me(jwt));
    }

    @PutMapping("/profile")
    public Map<String, Object> updateProfile(@Valid @RequestBody ProfileRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        User user = me(jwt);
        String mobile = request.mobile() == null ? "" : request.mobile().trim();
        if (!mobile.isEmpty()) {
            if (!mobile.matches("^[6-9]\\d{9}$")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid 10-digit mobile number.");
            }
            if (!mobile.equals(user.getMobile()) && users.existsByMobile(mobile)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Mobile number already exists.");
            }
        }
        user.setFullName(request.fullName().trim());
        user.setMobile(mobile.isEmpty() ? null : mobile);
        user.setUpdatedAt(Instant.now());
        return profileOf(users.save(user));
    }

    @PostMapping("/profile/password")
    public Map<String, String> changePassword(@Valid @RequestBody PasswordRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        User user = me(jwt);
        if (!encoder.matches(request.currentPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
        }
        user.setPassword(encoder.encode(request.newPassword()));
        user.setUpdatedAt(Instant.now());
        users.save(user);
        return Map.of("message", "Password changed. Use the new password the next time you sign in.");
    }

    @GetMapping("/settings")
    public AppSettings getSettings() {
        return settings.findById("global").orElseGet(AppSettings::new);
    }

    @PutMapping("/settings")
    public AppSettings saveSettings(@Valid @RequestBody SettingsRequest request) {
        AppSettings s = settings.findById("global").orElseGet(AppSettings::new);
        if (request.organization() != null)
            s.setOrganization(request.organization().trim());
        if (request.supportEmail() != null)
            s.setSupportEmail(request.supportEmail().trim());
        if (request.supportPhone() != null)
            s.setSupportPhone(request.supportPhone().trim());
        if (request.address() != null)
            s.setAddress(request.address().trim());
        if (request.workingHours() != null)
            s.setWorkingHours(request.workingHours().trim());
        s.setUpdatedAt(Instant.now());
        return settings.save(s);
    }

    private User me(Jwt jwt) {
        return users.findByEmail(jwt.getSubject())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
    }

    private Map<String, Object> profileOf(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("fullName", u.getFullName());
        m.put("email", u.getEmail());
        m.put("mobile", u.getMobile() == null ? "" : u.getMobile());
        m.put("role", u.getRole().name());
        m.put("createdAt", u.getCreatedAt());
        return m;
    }
}
