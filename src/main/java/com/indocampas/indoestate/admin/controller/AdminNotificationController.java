// package com.indocampas.indoestate.admin.controller;

// import java.time.Instant;
// import java.util.List;
// import java.util.Locale;

// import jakarta.validation.Valid;
// import jakarta.validation.constraints.NotBlank;
// import jakarta.validation.constraints.Size;

// import org.springframework.http.HttpStatus;
// import org.springframework.web.bind.annotation.*;
// import org.springframework.web.server.ResponseStatusException;

// import com.indocampas.indoestate.notifications.Notification;
// import com.indocampas.indoestate.notifications.NotificationRepository;
// import com.indocampas.indoestate.users.model.User;
// import com.indocampas.indoestate.users.model.UserRole;
// import com.indocampas.indoestate.users.repository.UserRepository;

// @RestController
// @RequestMapping("/api/v1/admin/notifications")
// public class AdminNotificationController {

//         private final UserRepository users;
//         private final NotificationRepository notifications;

//         public AdminNotificationController(
//                         UserRepository users,
//                         NotificationRepository notifications) {
//                 this.users = users;
//                 this.notifications = notifications;
//         }

//         public record BroadcastRequest(
//                         @NotBlank @Size(max = 140) String title,
//                         @NotBlank @Size(max = 2000) String body,
//                         String type,
//                         String audience) {
//         }

//         public record BroadcastResponse(
//                         int recipients,
//                         String message) {
//         }

//         @PostMapping
//         @ResponseStatus(HttpStatus.CREATED)
//         public BroadcastResponse broadcast(
//                         @Valid @RequestBody BroadcastRequest request) {

//                 String audience = request.audience() == null
//                                 ? "ALL"
//                                 : request.audience().trim().toUpperCase(Locale.ROOT);

//                 if (!List.of("ALL", "BUYER", "SELLER").contains(audience)) {
//                         throw new ResponseStatusException(
//                                         HttpStatus.BAD_REQUEST, "Invalid notification audience.");
//                 }

//                 List<User> recipients = users.findAll().stream()
//                                 .filter(User::isActive)
//                                 .filter(user -> {
//                                         if (audience.equals("ALL"))
//                                                 return true;
//                                         if (audience.equals("BUYER"))
//                                                 return user.getRole() == UserRole.BUYER;
//                                         return user.getRole() == UserRole.SELLER;
//                                 })
//                                 .toList();

//                 Instant now = Instant.now();

//                 List<Notification> records = recipients.stream()
//                                 .map(user -> {
//                                         Notification notification = new Notification();
//                                         notification.setUserEmail(user.getEmail());
//                                         notification.setAdmin(false);
//                                         notification.setType(
//                                                         request.type() == null || request.type().isBlank()
//                                                                         ? "GENERAL"
//                                                                         : request.type().trim());
//                                         notification.setTitle(request.title().trim());
//                                         notification.setBody(request.body().trim());
//                                         notification.setRead(false);
//                                         notification.setCreatedAt(now);
//                                         return notification;
//                                 })
//                                 .toList();

//                 notifications.saveAll(records);

//                 return new BroadcastResponse(
//                                 records.size(), "Notification sent successfully.");
//         }
// }

package com.indocampas.indoestate.admin.controller;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.notifications.Notification;
import com.indocampas.indoestate.notifications.NotificationRepository;
import com.indocampas.indoestate.push.PushService;
import com.indocampas.indoestate.users.model.User;
import com.indocampas.indoestate.users.model.UserRole;
import com.indocampas.indoestate.users.repository.UserRepository;

@RestController
@RequestMapping("/api/v1/admin/notifications")
public class AdminNotificationController {

        private final UserRepository users;
        private final NotificationRepository notifications;
        private final PushService push;

        public AdminNotificationController(
                        UserRepository users,
                        NotificationRepository notifications,
                        PushService push) {
                this.push = push;
                this.users = users;
                this.notifications = notifications;
        }

        public record BroadcastRequest(
                        @NotBlank @Size(max = 140) String title,
                        @NotBlank @Size(max = 2000) String body,
                        String type,
                        String audience) {
        }

        public record BroadcastResponse(
                        int recipients,
                        String message) {
        }

        @PostMapping
        @ResponseStatus(HttpStatus.CREATED)
        public BroadcastResponse broadcast(
                        @Valid @RequestBody BroadcastRequest request) {

                String audience = request.audience() == null
                                ? "ALL"
                                : request.audience().trim().toUpperCase(Locale.ROOT);

                if (!List.of("ALL", "BUYER", "SELLER").contains(audience)) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST, "Invalid notification audience.");
                }

                List<User> recipients = users.findAll().stream()
                                .filter(User::isActive)
                                .filter(user -> {
                                        if (audience.equals("ALL"))
                                                return true;
                                        if (audience.equals("BUYER"))
                                                return user.getRole() == UserRole.BUYER;
                                        return user.getRole() == UserRole.SELLER;
                                })
                                .toList();

                Instant now = Instant.now();

                List<Notification> records = recipients.stream()
                                .map(user -> {
                                        Notification notification = new Notification();
                                        notification.setUserEmail(user.getEmail());
                                        notification.setAdmin(false);
                                        notification.setType(
                                                        request.type() == null || request.type().isBlank()
                                                                        ? "GENERAL"
                                                                        : request.type().trim());
                                        notification.setTitle(request.title().trim());
                                        notification.setBody(request.body().trim());
                                        notification.setRead(false);
                                        notification.setCreatedAt(now);
                                        return notification;
                                })
                                .toList();

                notifications.saveAll(records);
                push.sendToUsers(
                                recipients.stream().map(User::getEmail).toList(),
                                request.title().trim(), request.body().trim(),
                                java.util.Map.of("type", records.isEmpty() ? "GENERAL" : records.get(0).getType()));

                return new BroadcastResponse(
                                records.size(), "Notification sent successfully.");
        }
}
