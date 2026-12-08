// package com.indocampas.indoestate.users.service;

// import com.indocampas.indoestate.common.exception.UserAlreadyExistsException;
// import com.indocampas.indoestate.users.dto.LoginRequest;
// import com.indocampas.indoestate.users.dto.LoginResponse;
// import com.indocampas.indoestate.users.dto.RegisterRequest;
// import com.indocampas.indoestate.users.dto.RegisterResponse;
// import com.indocampas.indoestate.users.model.User;
// import com.indocampas.indoestate.users.model.UserRole;
// import com.indocampas.indoestate.users.repository.UserRepository;

// import org.springframework.http.HttpStatus;
// import org.springframework.security.crypto.password.PasswordEncoder;
// import org.springframework.stereotype.Service;
// import org.springframework.web.server.ResponseStatusException;

// import java.time.Instant;
// import java.util.Locale;

// @Service
// public class UserService {

//         private final UserRepository userRepository;
//         private final PasswordEncoder passwordEncoder;
//         private final JwtTokenService jwtTokenService;

//         public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
//                            JwtTokenService jwtTokenService) {
//                 this.userRepository = userRepository;
//                 this.passwordEncoder = passwordEncoder;
//                 this.jwtTokenService = jwtTokenService;
//         }

//         public RegisterResponse register(RegisterRequest request) {

//                 String email = request.getEmail()
//                                 .trim()
//                                 .toLowerCase(Locale.ROOT);

//                 String mobile = request.getMobile() == null
//                                 ? null
//                                 : request.getMobile().trim();
//                 if (mobile != null && mobile.isEmpty()) {
//                         mobile = null;
//                 }

//                 if (userRepository.existsByEmail(email)) {
//                         throw new UserAlreadyExistsException(
//                                         "An account with this email already exists.");
//                 }

//                 if (mobile != null && userRepository.existsByMobile(mobile)) {
//                         throw new UserAlreadyExistsException(
//                                         "An account with this mobile number already exists.");
//                 }

//                 UserRole role = request.getRole() == null
//                                 ? UserRole.BUYER
//                                 : request.getRole();

//                 if (role == UserRole.ADMIN) {
//                         throw new ResponseStatusException(
//                                         HttpStatus.FORBIDDEN,
//                                         "Admin registration is not allowed.");
//                 }

//                 Instant now = Instant.now();

//                 User user = new User();

//                 user.setFullName(request.getFullName().trim());
//                 user.setEmail(email);
//                 user.setMobile(mobile);

//                 user.setPassword(
//                                 passwordEncoder.encode(request.getPassword()));

//                 user.setRole(role);
//                 user.setActive(true);
//                 user.setCreatedAt(now);
//                 user.setUpdatedAt(now);

//                 User savedUser = userRepository.save(user);

//                 JwtTokenService.Token token = jwtTokenService.issue(savedUser);
//                 return new RegisterResponse(savedUser.getId(), savedUser.getFullName(),
//                         savedUser.getEmail(), savedUser.getMobile(), savedUser.getRole(),
//                         savedUser.getCreatedAt(), token.accessToken(), "Bearer", token.expiresIn(),
//                         "Registration successful.");
//         }

//         public LoginResponse updateRole(String email, UserRole role) {
//                 if (role == null || role == UserRole.ADMIN) {
//                         throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose Buyer or Seller role.");
//                 }
//                 User user = userRepository.findByEmail(email)
//                         .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User account not found."));
//                 if (!user.isActive()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account is disabled.");
//                 if (user.getRole() == UserRole.ADMIN) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin role cannot be changed here.");
//                 user.setRole(role); user.setUpdatedAt(Instant.now());
//                 User saved = userRepository.save(user);
//                 JwtTokenService.Token token = jwtTokenService.issue(saved);
//                 return new LoginResponse(saved.getId(), saved.getFullName(), saved.getEmail(), saved.getMobile(),
//                         saved.getRole(), token.accessToken(), "Bearer", token.expiresIn(), "Role updated successfully.");
//         }

//         public LoginResponse login(LoginRequest request) {

//                 String email = request.getEmail()
//                                 .trim()
//                                 .toLowerCase(Locale.ROOT);

//                 User user = userRepository.findByEmail(email)
//                                 .filter(found -> passwordEncoder.matches(
//                                                 request.getPassword(), found.getPassword()))
//                                 .orElseThrow(() -> new ResponseStatusException(
//                                                 HttpStatus.UNAUTHORIZED,
//                                                 "Invalid email or password."));

//                 if (!user.isActive()) {
//                         throw new ResponseStatusException(
//                                         HttpStatus.FORBIDDEN,
//                                         "This account is disabled. Please contact support.");
//                 }

//                 JwtTokenService.Token token = jwtTokenService.issue(user);
//                 return new LoginResponse(user.getId(), user.getFullName(), user.getEmail(),
//                         user.getMobile(), user.getRole(), token.accessToken(), "Bearer",
//                         token.expiresIn(), "Login successful.");
//         }
// }

package com.indocampas.indoestate.users.service;

import com.indocampas.indoestate.common.exception.UserAlreadyExistsException;
import com.indocampas.indoestate.users.dto.LoginRequest;
import com.indocampas.indoestate.users.dto.LoginResponse;
import com.indocampas.indoestate.users.dto.RegisterRequest;
import com.indocampas.indoestate.users.dto.RegisterResponse;
import com.indocampas.indoestate.users.model.User;
import com.indocampas.indoestate.users.model.UserRole;
import com.indocampas.indoestate.users.repository.UserRepository;

import com.indocampas.indoestate.otp.service.OtpService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Locale;

@Service
public class UserService {

        private final UserRepository userRepository;
        private final PasswordEncoder passwordEncoder;
        private final JwtTokenService jwtTokenService;
        private final OtpService otpService;
        private final boolean otpRequired;

        public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                        JwtTokenService jwtTokenService, OtpService otpService,
                        @Value("${app.otp.required:true}") boolean otpRequired) {
                this.otpService = otpService;
                this.otpRequired = otpRequired;
                this.userRepository = userRepository;
                this.passwordEncoder = passwordEncoder;
                this.jwtTokenService = jwtTokenService;
        }

        public RegisterResponse register(RegisterRequest request) {

                String email = request.getEmail()
                                .trim()
                                .toLowerCase(Locale.ROOT);

                String mobile = request.getMobile() == null
                                ? null
                                : request.getMobile().trim();
                if (mobile != null && mobile.isEmpty()) {
                        mobile = null;
                }

                if (userRepository.existsByEmail(email)) {
                        throw new UserAlreadyExistsException(
                                        "An account with this email already exists.");
                }

                if (mobile != null && userRepository.existsByMobile(mobile)) {
                        throw new UserAlreadyExistsException(
                                        "An account with this mobile number already exists.");
                }

                UserRole role = request.getRole() == null
                                ? UserRole.BUYER
                                : request.getRole();

                if (role == UserRole.ADMIN) {
                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "Admin registration is not allowed.");
                }

                if (otpRequired) {
                        otpService.verify(email, OtpService.Purpose.REGISTER, request.getEmailOtp());
                }

                Instant now = Instant.now();

                User user = new User();

                user.setFullName(request.getFullName().trim());
                user.setEmail(email);
                user.setMobile(mobile);

                user.setPassword(
                                passwordEncoder.encode(request.getPassword()));

                user.setRole(role);
                user.setActive(true);
                user.setEmailVerified(otpRequired);
                user.setCreatedAt(now);
                user.setUpdatedAt(now);
                user.setLastLoginAt(now);
                user.setLastActiveAt(now);

                User savedUser = userRepository.save(user);

                JwtTokenService.Token token = jwtTokenService.issue(savedUser);
                return new RegisterResponse(savedUser.getId(), savedUser.getFullName(),
                                savedUser.getEmail(), savedUser.getMobile(), savedUser.getRole(),
                                savedUser.getCreatedAt(), token.accessToken(), "Bearer", token.expiresIn(),
                                "Registration successful.");
        }

        public void resetPassword(String email, String code, String newPassword) {
                User user = userRepository.findByEmail(email)
                                .filter(User::isActive)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                                "Incorrect or expired code."));
                otpService.verify(email, OtpService.Purpose.RESET, code);
                user.setPassword(passwordEncoder.encode(newPassword));
                user.setEmailVerified(true);
                user.setUpdatedAt(Instant.now());
                userRepository.save(user);
        }

        public LoginResponse updateRole(String email, UserRole role) {
                if (role == null || role == UserRole.ADMIN) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose Buyer or Seller role.");
                }
                User user = userRepository.findByEmail(email)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                "User account not found."));
                if (!user.isActive())
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account is disabled.");
                Instant now = Instant.now();
                user.setLastLoginAt(now);
                user.setLastActiveAt(now);
                userRepository.save(user);
                if (user.getRole() == UserRole.ADMIN)
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin role cannot be changed here.");
                user.setRole(role);
                user.setUpdatedAt(Instant.now());
                User saved = userRepository.save(user);
                JwtTokenService.Token token = jwtTokenService.issue(saved);
                return new LoginResponse(saved.getId(), saved.getFullName(), saved.getEmail(), saved.getMobile(),
                                saved.getRole(), token.accessToken(), "Bearer", token.expiresIn(),
                                "Role updated successfully.");
        }

        public LoginResponse login(LoginRequest request) {

                String email = request.getEmail()
                                .trim()
                                .toLowerCase(Locale.ROOT);

                User user = userRepository.findByEmail(email)
                                .filter(found -> passwordEncoder.matches(
                                                request.getPassword(), found.getPassword()))
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.UNAUTHORIZED,
                                                "Invalid email or password."));

                if (!user.isActive()) {
                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "This account is disabled. Please contact support.");

                }

                JwtTokenService.Token token = jwtTokenService.issue(user);
                return new LoginResponse(user.getId(), user.getFullName(), user.getEmail(),
                                user.getMobile(), user.getRole(), token.accessToken(), "Bearer",
                                token.expiresIn(), "Login successful.");
        }

        public User getProfile(String email) {
                User user = userRepository.findByEmail(email)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "User account not found."));
                if (!user.isActive()) {
                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN, "This account is disabled.");
                }
                return user;
        }

        public LoginResponse updateProfile(String email, String fullName, String mobile) {
                User user = getProfile(email);

                if (user.getRole() == UserRole.ADMIN) {
                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN, "Admin profile cannot be edited here.");
                }

                String name = fullName == null ? "" : fullName.trim();
                if (name.length() < 2 || name.length() > 100) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST, "Name must be 2–100 characters.");
                }

                String cleanMobile = mobile == null ? null : mobile.trim();
                if (cleanMobile != null && cleanMobile.isEmpty()) {
                        cleanMobile = null;
                }
                if (cleanMobile != null
                                && !cleanMobile.equals(user.getMobile())
                                && userRepository.existsByMobile(cleanMobile)) {
                        throw new UserAlreadyExistsException(
                                        "An account with this mobile number already exists.");
                }

                user.setFullName(name);
                user.setMobile(cleanMobile);
                user.setUpdatedAt(Instant.now());
                User saved = userRepository.save(user);

                JwtTokenService.Token token = jwtTokenService.issue(saved);
                return new LoginResponse(saved.getId(), saved.getFullName(), saved.getEmail(),
                                saved.getMobile(), saved.getRole(), token.accessToken(), "Bearer",
                                token.expiresIn(), "Profile updated successfully.");
        }
}
