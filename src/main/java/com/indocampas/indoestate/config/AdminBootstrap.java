package com.indocampas.indoestate.config;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.indocampas.indoestate.users.model.User;
import com.indocampas.indoestate.users.model.UserRole;
import com.indocampas.indoestate.users.repository.UserRepository;

@Configuration
public class AdminBootstrap {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    @Bean
    CommandLineRunner createConfiguredAdmin(
            UserRepository users,
            PasswordEncoder encoder,
            @Value("${app.bootstrap-admin.email:}") String email,
            @Value("${app.bootstrap-admin.password:}") String password,
            @Value("${app.bootstrap-admin.name:Indo Estate Admin}") String name,
            @Value("${app.bootstrap-admin.update-existing:false}") boolean updateExisting) {

        return args -> {
            if (email == null || email.isBlank()) {
                log.warn("Admin bootstrap skipped: app.bootstrap-admin.email is empty.");
                return;
            }

            if (password == null || password.length() < 12) {
                log.error("Admin bootstrap skipped: configure a password with at least 12 characters.");
                return;
            }

            String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
            Optional<User> existingUser = users.findByEmail(normalizedEmail);
            Instant now = Instant.now();

            if (existingUser.isPresent()) {
                User existing = existingUser.get();

                if (!updateExisting) {
                    if (existing.getRole() != UserRole.ADMIN) {
                        log.error(
                                "Admin bootstrap found an existing account for {} with role {}. "
                                        + "It was NOT promoted. Set app.bootstrap-admin.update-existing=true "
                                        + "temporarily to explicitly convert this account.",
                                normalizedEmail,
                                existing.getRole());
                    } else {
                        log.info("Configured admin account already exists: {}", normalizedEmail);
                    }
                    return;
                }

                existing.setFullName(name);
                existing.setPassword(encoder.encode(password));
                existing.setRole(UserRole.ADMIN);
                existing.setActive(true);
                existing.setUpdatedAt(now);
                users.save(existing);

                log.warn("Configured admin account was updated and assigned ADMIN role: {}", normalizedEmail);
                return;
            }

            User admin = new User();
            admin.setFullName(name);
            admin.setEmail(normalizedEmail);
            admin.setPassword(encoder.encode(password));
            admin.setRole(UserRole.ADMIN);
            admin.setActive(true);
            admin.setCreatedAt(now);
            admin.setUpdatedAt(now);

            users.save(admin);
            log.info("Configured administrator account created: {}", normalizedEmail);
        };
    }
}
