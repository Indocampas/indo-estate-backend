
// package com.indocampas.indoestate.notifications;

// import java.util.List;
// import java.util.Map;

// import org.springframework.http.HttpStatus;
// import org.springframework.security.core.annotation.AuthenticationPrincipal;
// import org.springframework.security.oauth2.jwt.Jwt;
// import org.springframework.web.bind.annotation.DeleteMapping;
// import org.springframework.web.bind.annotation.GetMapping;
// import org.springframework.web.bind.annotation.PathVariable;
// import org.springframework.web.bind.annotation.PostMapping;
// import org.springframework.web.bind.annotation.RequestMapping;
// import org.springframework.web.bind.annotation.ResponseStatus;
// import org.springframework.web.bind.annotation.RestController;

// @RestController
// @RequestMapping("/api/v1")
// public class NotificationController {

//     private final NotificationRepository repo;

//     public NotificationController(NotificationRepository repo) {
//         this.repo = repo;
//     }

//     @GetMapping("/notifications")
//     public List<Notification> mine(@AuthenticationPrincipal Jwt jwt) {
//         return repo.findByUserEmailOrderByCreatedAtDesc(jwt.getSubject());
//     }

//     @GetMapping("/notifications/unread-count")
//     public Map<String, Long> unread(@AuthenticationPrincipal Jwt jwt) {
//         return Map.of("count", repo.countByUserEmailAndReadFalse(jwt.getSubject()));
//     }

//     @PostMapping("/notifications/{id}/read")
//     public Map<String, Boolean> read(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
//         repo.findById(id).filter(n -> jwt.getSubject().equals(n.getUserEmail())).ifPresent(n -> {
//             n.setRead(true);
//             repo.save(n);
//         });
//         return Map.of("ok", true);
//     }

//     @PostMapping("/notifications/read-all")
//     public Map<String, Boolean> readAll(@AuthenticationPrincipal Jwt jwt) {
//         List<Notification> items = repo.findByUserEmailOrderByCreatedAtDesc(jwt.getSubject());
//         items.forEach(n -> n.setRead(true));
//         repo.saveAll(items);
//         return Map.of("ok", true);
//     }

//     @DeleteMapping("/notifications/{id}")
//     @ResponseStatus(HttpStatus.NO_CONTENT)
//     public void deleteMine(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
//         repo.findById(id)
//                 .filter(n -> jwt.getSubject().equals(n.getUserEmail()))
//                 .ifPresent(repo::delete);
//     }

//     @GetMapping("/admin/notifications")
//     public List<Notification> adminList() {
//         return repo.findByAdminTrueOrderByCreatedAtDesc();
//     }

//     @PostMapping("/admin/notifications/{id}/read")
//     public Map<String, Boolean> adminRead(@PathVariable String id) {
//         repo.findById(id).filter(Notification::isAdmin).ifPresent(n -> {
//             n.setRead(true);
//             repo.save(n);
//         });
//         return Map.of("ok", true);
//     }

//     @PostMapping("/admin/notifications/{id}/unread")
//     public Map<String, Boolean> adminUnread(@PathVariable String id) {
//         repo.findById(id).filter(Notification::isAdmin).ifPresent(n -> {
//             n.setRead(false);
//             repo.save(n);
//         });
//         return Map.of("ok", true);
//     }

//     @PostMapping("/admin/notifications/read-all")
//     public Map<String, Boolean> adminReadAll() {
//         List<Notification> items = repo.findByAdminTrueOrderByCreatedAtDesc();
//         items.forEach(n -> n.setRead(true));
//         repo.saveAll(items);
//         return Map.of("ok", true);
//     }

//     @DeleteMapping("/admin/notifications/{id}")
//     @ResponseStatus(HttpStatus.NO_CONTENT)
//     public void adminDelete(@PathVariable String id) {
//         repo.findById(id).filter(Notification::isAdmin).ifPresent(repo::delete);
//     }

//     @DeleteMapping("/admin/notifications")
//     @ResponseStatus(HttpStatus.NO_CONTENT)
//     public void adminClear() {
//         repo.deleteByAdminTrue();
//     }
// }

package com.indocampas.indoestate.notifications;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class NotificationController {

    private final NotificationRepository repo;

    public NotificationController(NotificationRepository repo) {
        this.repo = repo;
    }

    @GetMapping("/notifications")
    public List<Notification> mine(@AuthenticationPrincipal Jwt jwt) {
        return repo.findByUserEmailOrderByCreatedAtDesc(jwt.getSubject());
    }

    @GetMapping("/notifications/unread-count")
    public Map<String, Long> unread(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("count", repo.countByUserEmailAndReadFalse(jwt.getSubject()));
    }

    @PostMapping("/notifications/{id}/read")
    public Map<String, Boolean> read(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        repo.findById(id).filter(n -> jwt.getSubject().equals(n.getUserEmail())).ifPresent(n -> {
            n.setRead(true);
            repo.save(n);
        });
        return Map.of("ok", true);
    }

    @PostMapping("/notifications/read-all")
    public Map<String, Boolean> readAll(@AuthenticationPrincipal Jwt jwt) {
        List<Notification> items = repo.findByUserEmailOrderByCreatedAtDesc(jwt.getSubject());
        items.forEach(n -> n.setRead(true));
        repo.saveAll(items);
        return Map.of("ok", true);
    }

    @PostMapping("/notifications/read-related/{relatedId}")
    public Map<String, Boolean> readRelated(@PathVariable String relatedId, @AuthenticationPrincipal Jwt jwt) {
        List<Notification> items = repo.findByUserEmailAndRelatedIdAndReadFalse(jwt.getSubject(), relatedId);
        items.forEach(n -> n.setRead(true));
        repo.saveAll(items);
        return Map.of("ok", true);
    }

    @DeleteMapping("/notifications/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMine(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        repo.findById(id)
                .filter(n -> jwt.getSubject().equals(n.getUserEmail()))
                .ifPresent(repo::delete);
    }

    @GetMapping("/admin/notifications")
    public List<Notification> adminList() {
        return repo.findByAdminTrueOrderByCreatedAtDesc();
    }

    @PostMapping("/admin/notifications/{id}/read")
    public Map<String, Boolean> adminRead(@PathVariable String id) {
        repo.findById(id).filter(Notification::isAdmin).ifPresent(n -> {
            n.setRead(true);
            repo.save(n);
        });
        return Map.of("ok", true);
    }

    @PostMapping("/admin/notifications/{id}/unread")
    public Map<String, Boolean> adminUnread(@PathVariable String id) {
        repo.findById(id).filter(Notification::isAdmin).ifPresent(n -> {
            n.setRead(false);
            repo.save(n);
        });
        return Map.of("ok", true);
    }

    @PostMapping("/admin/notifications/read-related/{relatedId}")
    public Map<String, Boolean> adminReadRelated(@PathVariable String relatedId) {
        List<Notification> items = repo.findByAdminTrueAndRelatedIdAndReadFalse(relatedId);
        items.forEach(n -> n.setRead(true));
        repo.saveAll(items);
        return Map.of("ok", true);
    }

    @PostMapping("/admin/notifications/read-all")
    public Map<String, Boolean> adminReadAll() {
        List<Notification> items = repo.findByAdminTrueOrderByCreatedAtDesc();
        items.forEach(n -> n.setRead(true));
        repo.saveAll(items);
        return Map.of("ok", true);
    }

    @DeleteMapping("/admin/notifications/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void adminDelete(@PathVariable String id) {
        repo.findById(id).filter(Notification::isAdmin).ifPresent(repo::delete);
    }

    @DeleteMapping("/admin/notifications")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void adminClear() {
        repo.deleteByAdminTrue();
    }
}
