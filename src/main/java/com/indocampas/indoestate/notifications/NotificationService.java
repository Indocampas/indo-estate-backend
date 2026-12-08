// package com.indocampas.indoestate.notifications;

// import java.time.Instant;

// import org.springframework.stereotype.Service;

// @Service
// public class NotificationService {

//     private final NotificationRepository repo;

//     public NotificationService(NotificationRepository repo) {
//         this.repo = repo;
//     }

//     public void toUser(String email, String type, String title, String body, String relatedId) {
//         if (email == null || email.isBlank()) {
//             return;
//         }
//         Notification n = base(type, title, body, relatedId);
//         n.setUserEmail(email);
//         repo.save(n);
//     }

//     public void toAdmins(String type, String title, String body, String relatedId) {
//         Notification n = base(type, title, body, relatedId);
//         n.setAdmin(true);
//         repo.save(n);
//     }

//     private Notification base(String type, String title, String body, String relatedId) {
//         Notification n = new Notification();
//         n.setType(type);
//         n.setTitle(title);
//         n.setBody(body);
//         n.setRelatedId(relatedId);
//         n.setCreatedAt(Instant.now());
//         return n;
//     }
// }

package com.indocampas.indoestate.notifications;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.indocampas.indoestate.users.model.User;
import com.indocampas.indoestate.users.model.UserRole;
import com.indocampas.indoestate.users.repository.UserRepository;

import com.indocampas.indoestate.push.PushService;

import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final NotificationRepository repo;
    private final PushService push;
    private final UserRepository users;

    public NotificationService(NotificationRepository repo, PushService push, UserRepository users) {
        this.repo = repo;
        this.push = push;
        this.users = users;
    }

    public void toUsers(Collection<String> emails, String type, String title, String body, String relatedId) {
        if (emails == null || emails.isEmpty())
            return;
        List<String> unique = emails.stream().filter(e -> e != null && !e.isBlank()).distinct().toList();
        List<Notification> rows = new ArrayList<>();
        for (String email : unique) {
            Notification n = base(type, title, body, relatedId);
            n.setUserEmail(email);
            rows.add(n);
        }
        if (rows.isEmpty())
            return;
        repo.saveAll(rows);
        push.sendToUsers(unique, title, body, data(type, relatedId));
    }

    public void toAudience(String audience, String type, String title, String body, String relatedId,
            String excludeEmail) {
        String a = audience == null ? "ALL" : audience.trim().toUpperCase(Locale.ROOT);
        List<UserRole> roles = switch (a) {
            case "BUYER" -> List.of(UserRole.BUYER);
            case "SELLER" -> List.of(UserRole.SELLER);
            default -> List.of(UserRole.BUYER, UserRole.SELLER);
        };
        List<String> emails = users.findByActiveTrueAndRoleIn(roles).stream().map(User::getEmail)
                .filter(e -> excludeEmail == null || !e.equalsIgnoreCase(excludeEmail)).toList();
        toUsers(emails, type, title, body, relatedId);
    }

    private static Map<String, String> data(String type, String relatedId) {
        Map<String, String> m = new HashMap<>();
        m.put("type", type == null ? "GENERAL" : type);
        if (relatedId != null)
            m.put("relatedId", relatedId);
        return m;
    }

    public void toUser(String email, String type, String title, String body, String relatedId) {
        if (email == null || email.isBlank()) {
            return;
        }
        Notification n = base(type, title, body, relatedId);
        n.setUserEmail(email);
        repo.save(n);
        push.sendToUser(email, title, body, data(type, relatedId));
    }

    public void toAdmins(String type, String title, String body, String relatedId) {
        Notification n = base(type, title, body, relatedId);
        n.setAdmin(true);
        repo.save(n);
        push.sendToAdmins(title, body, data(type, relatedId));
    }

    private Notification base(String type, String title, String body, String relatedId) {
        Notification n = new Notification();
        n.setType(type);
        n.setTitle(title);
        n.setBody(body);
        n.setRelatedId(relatedId);
        n.setCreatedAt(Instant.now());
        return n;
    }
}
