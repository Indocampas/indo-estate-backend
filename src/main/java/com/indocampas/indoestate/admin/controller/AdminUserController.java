package com.indocampas.indoestate.admin.controller;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.favourites.FavouriteRepository;
import com.indocampas.indoestate.notifications.NotificationRepository;
import com.indocampas.indoestate.users.model.User;
import com.indocampas.indoestate.users.model.UserRole;
import com.indocampas.indoestate.users.repository.UserRepository;

@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final FavouriteRepository favourites;
    private final NotificationRepository notificationRepo;

    public AdminUserController(
            UserRepository users,
            PasswordEncoder passwordEncoder,
            FavouriteRepository favourites,
            NotificationRepository notificationRepo) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.favourites = favourites;
        this.notificationRepo = notificationRepo;
    }

    public record UserRequest(
            @NotBlank @Size(min = 2, max = 100) String fullName,
            @NotBlank @Email String email,
            String mobile,
            UserRole role,
            Boolean active,
            @Size(min = 8, max = 72) String password) {
    }

    public record UserResponse(
            String id,
            String fullName,
            String email,
            String mobile,
            UserRole role,
            boolean active,
            Instant createdAt,
            Instant updatedAt,
            Instant lastLoginAt,
            Instant lastActiveAt) {
    }

    @GetMapping
    public List<UserResponse> list() {
        return users.findAll().stream()
                .map(this::response)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody UserRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String mobile = clean(request.mobile());

        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Email already exists.");
        }

        if (!mobile.isEmpty() && users.existsByMobile(mobile)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Mobile number already exists.");
        }

        if (request.password() == null || request.password().length() < 8) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "A password of at least 8 characters is required.");
        }

        UserRole role = request.role() == null
                ? UserRole.BUYER
                : request.role();

        if (role == UserRole.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Admin accounts cannot be created here.");
        }

        Instant now = Instant.now();

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setMobile(mobile.isEmpty() ? null : mobile);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setActive(request.active() == null || request.active());
        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        return response(users.save(user));
    }

    @PutMapping("/{id}")
    public UserResponse update(
            @PathVariable String id,
            @Valid @RequestBody UserRequest request) {

        User user = users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found."));

        if (user.getRole() == UserRole.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Admin accounts cannot be edited here.");
        }

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String mobile = clean(request.mobile());

        users.findByEmail(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Email already exists.");
            }
        });

        if (!mobile.isEmpty() && users.existsByMobile(mobile)
                && !mobile.equals(user.getMobile())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Mobile number already exists.");
        }

        UserRole role = request.role() == null
                ? user.getRole()
                : request.role();

        if (role == UserRole.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Admin role cannot be assigned here.");
        }

        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setMobile(mobile.isEmpty() ? null : mobile);
        user.setRole(role);

        if (request.active() != null) {
            user.setActive(request.active());
        }

        if (request.password() != null && !request.password().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.password()));
        }

        user.setUpdatedAt(Instant.now());

        return response(users.save(user));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt) {

        User user = users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found."));

        if (user.getRole() == UserRole.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Admin accounts cannot be deleted here.");
        }

        if (user.getEmail().equalsIgnoreCase(jwt.getSubject())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "You cannot delete your own account.");
        }

        favourites.deleteByUserEmail(user.getEmail());
        notificationRepo.deleteByUserEmail(user.getEmail());
        users.delete(user);
    }

    public record ActiveRequest(Boolean active) {
    }

    @PatchMapping("/{id}/active")
    public UserResponse setActive(@PathVariable String id, @RequestBody ActiveRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        if (request.active() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Active status is required.");
        }
        User user = users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        if (user.getRole() == UserRole.ADMIN || user.getEmail().equalsIgnoreCase(jwt.getSubject())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account cannot be deactivated here.");
        }
        user.setActive(request.active());
        user.setUpdatedAt(Instant.now());
        return response(users.save(user));
    }

    private UserResponse response(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getMobile(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getLastLoginAt(),
                user.getLastActiveAt());
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
