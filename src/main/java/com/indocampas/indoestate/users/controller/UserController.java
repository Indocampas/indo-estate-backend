// package com.indocampas.indoestate.users.controller;

// import com.indocampas.indoestate.users.dto.LoginRequest;
// import com.indocampas.indoestate.users.dto.LoginResponse;
// import com.indocampas.indoestate.users.dto.RegisterRequest;
// import com.indocampas.indoestate.users.dto.RegisterResponse;
// import com.indocampas.indoestate.users.service.UserService;

// import jakarta.validation.Valid;

// import org.springframework.http.HttpStatus;
// import org.springframework.http.ResponseEntity;
// import org.springframework.web.bind.annotation.*;
// import org.springframework.security.oauth2.jwt.Jwt;
// import org.springframework.security.core.annotation.AuthenticationPrincipal;
// import com.indocampas.indoestate.users.model.UserRole;
// import com.indocampas.indoestate.notifications.NotificationService;


// @RestController
// @RequestMapping("/api/v1/auth")
// public class UserController {

//     private final UserService userService;
//     private final NotificationService notifications;
    

//     public UserController(UserService userService, NotificationService notifications) {
//         this.userService = userService;
//         this.notifications = notifications;
//     }

//     @PostMapping("/register")
//     public ResponseEntity<RegisterResponse> register(
//             @Valid @RequestBody RegisterRequest request) {

//         RegisterResponse response = userService.register(request);
//         notifications.toAdmins("USER", "New user registered",
//                 response.fullName() + " joined as " + response.role().name().toLowerCase() + ".", response.id());

//         return ResponseEntity
//                 .status(HttpStatus.CREATED)
//                 .body(response);
//     }

//     public record RoleRequest(UserRole role) {}

//     @PatchMapping("/role")
//     public ResponseEntity<LoginResponse> updateRole(
//             @AuthenticationPrincipal Jwt jwt, @RequestBody RoleRequest request) {
//         return ResponseEntity.ok(userService.updateRole(jwt.getSubject(), request.role()));
//     }

//     @PostMapping("/login")
//     public ResponseEntity<LoginResponse> login(
//             @Valid @RequestBody LoginRequest request) {

//         return ResponseEntity.ok(userService.login(request));
//     }
// }
package com.indocampas.indoestate.users.controller;

import com.indocampas.indoestate.users.dto.LoginRequest;
import com.indocampas.indoestate.users.dto.LoginResponse;
import com.indocampas.indoestate.users.dto.RegisterRequest;
import com.indocampas.indoestate.users.dto.RegisterResponse;
import com.indocampas.indoestate.users.service.UserService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.indocampas.indoestate.users.model.UserRole;
import com.indocampas.indoestate.notifications.NotificationService;

@RestController
@RequestMapping("/api/v1/auth")
public class UserController {

    private final UserService userService;
    private final NotificationService notifications;

    public UserController(UserService userService, NotificationService notifications) {
        this.userService = userService;
        this.notifications = notifications;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        RegisterResponse response = userService.register(request);
        notifications.toAdmins("USER", "New user registered",
                response.fullName() + " joined as " + response.role().name().toLowerCase() + ".", response.id());
        notifications.toUser(response.email(), "WELCOME", "Welcome to Indo Campas",
                "Your account is ready. Explore verified properties or list your own.", null);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    public record RoleRequest(UserRole role) {}

    @PatchMapping("/role")
    public ResponseEntity<LoginResponse> updateRole(
            @AuthenticationPrincipal Jwt jwt, @RequestBody RoleRequest request) {
        return ResponseEntity.ok(userService.updateRole(jwt.getSubject(), request.role()));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(userService.login(request));
    }
}
