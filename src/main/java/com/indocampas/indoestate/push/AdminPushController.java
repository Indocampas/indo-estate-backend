package com.indocampas.indoestate.push;

import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/push")
public class AdminPushController {

    private final PushService push;

    public AdminPushController(PushService push) {
        this.push = push;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return push.stats();
    }

    @PostMapping("/test")
    public Map<String, Object> test(@AuthenticationPrincipal Jwt jwt) {
        push.sendToUser(jwt.getSubject(), "Indo Estate admin test",
                "Dashboard push notifications are working.", Map.of("type", "TEST"));
        return push.stats();
    }
}