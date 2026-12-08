// package com.indocampas.indoestate.push;

// import java.time.Instant;
// import java.util.List;
// import java.util.Map;

// import org.springframework.security.core.annotation.AuthenticationPrincipal;
// import org.springframework.security.oauth2.jwt.Jwt;
// import org.springframework.web.bind.annotation.DeleteMapping;
// import org.springframework.web.bind.annotation.PostMapping;
// import org.springframework.web.bind.annotation.RequestBody;
// import org.springframework.web.bind.annotation.RequestMapping;
// import org.springframework.web.bind.annotation.RequestParam;
// import org.springframework.web.bind.annotation.RestController;

// import jakarta.validation.Valid;
// import jakarta.validation.constraints.NotBlank;
// import jakarta.validation.constraints.Size;

// @RestController
// @RequestMapping("/api/v1/devices")
// public class DeviceController {

//     private final DeviceTokenRepository repo;

//     public DeviceController(DeviceTokenRepository repo) {
//         this.repo = repo;
//     }

//     public record RegisterRequest(@NotBlank @Size(max = 4096) String token, @Size(max = 20) String platform) {
//     }

//     @PostMapping
//     public Map<String, Boolean> register(@Valid @RequestBody RegisterRequest request,
//             @AuthenticationPrincipal Jwt jwt) {
//         List<String> roles = jwt.getClaimAsStringList("roles");
//         String role = roles == null ? "BUYER"
//                 : roles.contains("ADMIN") ? "ADMIN" : roles.contains("SELLER") ? "SELLER" : "BUYER";

//         DeviceToken t = repo.findByToken(request.token()).orElseGet(DeviceToken::new);
//         t.setToken(request.token());
//         t.setUserEmail(jwt.getSubject());
//         t.setRole(role);
//         t.setPlatform(request.platform() == null ? "unknown" : request.platform());
//         t.setUpdatedAt(Instant.now());
//         repo.save(t);
//         return Map.of("ok", true);
//     }

//     @DeleteMapping
//     public Map<String, Boolean> unregister(@RequestParam String token, @AuthenticationPrincipal Jwt jwt) {
//         repo.deleteByUserEmailAndToken(jwt.getSubject(), token);
//         return Map.of("ok", true);
//     }
// }
package com.indocampas.indoestate.push;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/v1/devices")
public class DeviceController {

    private final DeviceTokenRepository repo;
    private final PushService push;

    public DeviceController(DeviceTokenRepository repo, PushService push) {
        this.repo = repo;
        this.push = push;
    }

    public record RegisterRequest(@NotBlank @Size(max = 4096) String token, @Size(max = 20) String platform) {
    }

    @PostMapping
    public Map<String, Boolean> register(@Valid @RequestBody RegisterRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        String role = roles == null ? "BUYER"
                : roles.contains("ADMIN") ? "ADMIN" : roles.contains("SELLER") ? "SELLER" : "BUYER";
        save(request, jwt.getSubject(), role);
        return Map.of("ok", true);
    }

    @PostMapping("/guest")
    public Map<String, Boolean> registerGuest(@Valid @RequestBody RegisterRequest request) {
        save(request, null, "GUEST");
        return Map.of("ok", true);
    }

    @DeleteMapping
    public Map<String, Boolean> unregister(@RequestParam String token, @AuthenticationPrincipal Jwt jwt) {
        repo.deleteByUserEmailAndToken(jwt.getSubject(), token);
        return Map.of("ok", true);
    }

    @PostMapping("/test")
    public Map<String, Object> test(@AuthenticationPrincipal Jwt jwt) {
        int devices = repo.findByUserEmail(jwt.getSubject()).size();
        if (push.isEnabled() && devices > 0) {
            push.sendToUser(jwt.getSubject(), "Indo Estate test", "Push notifications are working.",
                    Map.of("type", "TEST"));
        }
        return Map.of("fcmEnabled", push.isEnabled(), "registeredDevices", devices);
    }

    private void save(RegisterRequest request, String email, String role) {
        DeviceToken t = repo.findByToken(request.token()).orElseGet(DeviceToken::new);
        t.setToken(request.token());
        t.setUserEmail(email);
        t.setRole(role);
        t.setPlatform(request.platform() == null ? "unknown" : request.platform());
        t.setUpdatedAt(Instant.now());
        repo.save(t);
    }
}
