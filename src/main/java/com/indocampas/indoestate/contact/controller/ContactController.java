// // package com.indocampas.indoestate.contact.controller;

// // import java.time.Instant;
// // import java.util.List;
// // import java.util.Set;

// // import org.springframework.http.HttpStatus;
// // import org.springframework.security.core.annotation.AuthenticationPrincipal;
// // import org.springframework.security.oauth2.jwt.Jwt;
// // import org.springframework.web.bind.annotation.*;
// // import org.springframework.web.server.ResponseStatusException;

// // import com.indocampas.indoestate.contact.dto.ContactMessage;
// // import com.indocampas.indoestate.contact.repository.ContactMessageRepository;
// // import com.indocampas.indoestate.notifications.NotificationService;
// // import com.indocampas.indoestate.users.repository.UserRepository;

// // import jakarta.validation.Valid;
// // import jakarta.validation.constraints.NotBlank;
// // import jakarta.validation.constraints.Size;

// // @RestController
// // @RequestMapping("/api/v1")
// // public class ContactController {

// //     private static final Set<String> STATUSES = Set.of("NEW", "READ", "REPLIED", "CLOSED");

// //     private final ContactMessageRepository messages;
// //     private final NotificationService notifications;
// //     private final UserRepository users;

// //     public ContactController(ContactMessageRepository messages, NotificationService notifications,
// //             UserRepository users) {
// //         this.messages = messages;
// //         this.notifications = notifications;
// //         this.users = users;
// //     }

// //     public record ContactRequest(
// //             @NotBlank @Size(max = 150) String subject,
// //             @NotBlank @Size(min = 10, max = 3000) String message) {
// //     }

// //     public record AdminUpdateRequest(String status, @Size(max = 2000) String adminNote) {
// //     }

// //     @PostMapping("/contact")
// //     @ResponseStatus(HttpStatus.CREATED)
// //     public ContactMessage send(@Valid @RequestBody ContactRequest request, @AuthenticationPrincipal Jwt jwt) {
// //         ContactMessage m = new ContactMessage();
// //         m.setUserEmail(jwt.getSubject());
// //         m.setUserName(jwt.getClaimAsString("name"));
// //         users.findByEmail(jwt.getSubject()).ifPresent(u -> {
// //             if (u.getFullName() != null && !u.getFullName().isBlank())
// //                 m.setUserName(u.getFullName());
// //             m.setUserMobile(u.getMobile());
// //         });
// //         List<String> roles = jwt.getClaimAsStringList("roles");
// //         m.setUserRole(roles != null && roles.contains("SELLER") ? "SELLER" : "BUYER");
// //         m.setSubject(request.subject().trim());
// //         m.setMessage(request.message().trim());
// //         m.setStatus("NEW");
// //         Instant now = Instant.now();
// //         m.setCreatedAt(now);
// //         m.setUpdatedAt(now);
// //         ContactMessage saved = messages.save(m);

// //         String who = saved.getUserName() == null || saved.getUserName().isBlank()
// //                 ? saved.getUserEmail()
// //                 : saved.getUserName();
// //         notifications.toAdmins("CONTACT", "New contact message",
// //                 who + ": " + saved.getSubject(), saved.getId());
// //         notifications.toUser(jwt.getSubject(), "CONTACT", "Message sent",
// //                 "We received your message \"" + saved.getSubject() + "\" and will get back to you.",
// //                 saved.getId());
// //         return saved;
// //     }

// //     @GetMapping("/contact/mine")
// //     public List<ContactMessage> mine(@AuthenticationPrincipal Jwt jwt) {
// //         return messages.findByUserEmailOrderByCreatedAtDesc(jwt.getSubject());
// //     }

// //     @GetMapping("/admin/contact")
// //     public List<ContactMessage> all() {
// //         return messages.findAllByOrderByCreatedAtDesc();
// //     }

// //     @PatchMapping("/admin/contact/{id}")
// //     public ContactMessage update(@PathVariable String id, @Valid @RequestBody AdminUpdateRequest request) {
// //         ContactMessage m = messages.findById(id)
// //                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));
// //         if (request.status() != null && !request.status().isBlank()) {
// //             String status = request.status().trim().toUpperCase();
// //             if (!STATUSES.contains(status))
// //                 throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid message status");
// //             m.setStatus(status);
// //         }
// //         if (request.adminNote() != null)
// //             m.setAdminNote(request.adminNote().trim());
// //         m.setUpdatedAt(Instant.now());
// //         return messages.save(m);
// //     }

// //     @DeleteMapping("/admin/contact/{id}")
// //     @ResponseStatus(HttpStatus.NO_CONTENT)
// //     public void delete(@PathVariable String id) {
// //         if (!messages.existsById(id))
// //             throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found");
// //         messages.deleteById(id);
// //     }
// // }
// package com.indocampas.indoestate.contact.controller;

// import java.time.Instant;
// import java.util.List;
// import java.util.Set;

// import org.springframework.http.HttpStatus;
// import org.springframework.security.core.annotation.AuthenticationPrincipal;
// import org.springframework.security.oauth2.jwt.Jwt;
// import org.springframework.web.bind.annotation.*;
// import org.springframework.web.server.ResponseStatusException;

// import com.indocampas.indoestate.contact.dto.ContactMessage;
// import com.indocampas.indoestate.contact.repository.ContactMessageRepository;
// import com.indocampas.indoestate.notifications.NotificationService;
// import com.indocampas.indoestate.users.repository.UserRepository;

// import jakarta.validation.Valid;
// import jakarta.validation.constraints.NotBlank;
// import jakarta.validation.constraints.Pattern;
// import jakarta.validation.constraints.Size;

// @RestController
// @RequestMapping("/api/v1")
// public class ContactController {

//     private static final Set<String> STATUSES = Set.of("NEW", "READ", "REPLIED", "CLOSED");

//     private final ContactMessageRepository messages;
//     private final NotificationService notifications;
//     private final UserRepository users;

//     public ContactController(ContactMessageRepository messages, NotificationService notifications,
//             UserRepository users) {
//         this.messages = messages;
//         this.notifications = notifications;
//         this.users = users;
//     }

//     public record ContactRequest(
//             @NotBlank @Size(max = 150) String subject,
//             @NotBlank @Size(min = 10, max = 3000) String message,
//             @Pattern(regexp = "^$|^[6-9]\\d{9}$") String phone) {
//     }

//     public record AdminUpdateRequest(String status, @Size(max = 2000) String adminNote) {
//     }

//     @PostMapping("/contact")
//     @ResponseStatus(HttpStatus.CREATED)
//     public ContactMessage send(@Valid @RequestBody ContactRequest request, @AuthenticationPrincipal Jwt jwt) {
//         ContactMessage m = new ContactMessage();
//         m.setUserEmail(jwt.getSubject());
//         m.setUserName(jwt.getClaimAsString("name"));
//         users.findByEmail(jwt.getSubject()).ifPresent(u -> {
//             if (u.getFullName() != null && !u.getFullName().isBlank())
//                 m.setUserName(u.getFullName());
//             m.setUserMobile(u.getMobile());
//         });
//         if ((m.getUserMobile() == null || m.getUserMobile().isBlank())
//                 && request.phone() != null && !request.phone().isBlank()) {
//             m.setUserMobile(request.phone().trim());
//         }
//         List<String> roles = jwt.getClaimAsStringList("roles");
//         m.setUserRole(roles != null && roles.contains("SELLER") ? "SELLER" : "BUYER");
//         m.setSubject(request.subject().trim());
//         m.setMessage(request.message().trim());
//         m.setStatus("NEW");
//         Instant now = Instant.now();
//         m.setCreatedAt(now);
//         m.setUpdatedAt(now);
//         ContactMessage saved = messages.save(m);

//         String who = saved.getUserName() == null || saved.getUserName().isBlank()
//                 ? saved.getUserEmail()
//                 : saved.getUserName();
//         notifications.toAdmins("CONTACT", "New contact message",
//                 who + ": " + saved.getSubject(), saved.getId());
//         notifications.toUser(jwt.getSubject(), "CONTACT", "Message sent",
//                 "We received your message \"" + saved.getSubject() + "\" and will get back to you.",
//                 saved.getId());
//         return saved;
//     }

//     @GetMapping("/contact/mine")
//     public List<ContactMessage> mine(@AuthenticationPrincipal Jwt jwt) {
//         return messages.findByUserEmailOrderByCreatedAtDesc(jwt.getSubject());
//     }

//     @GetMapping("/admin/contact")
//     public List<ContactMessage> all() {
//         return messages.findAllByOrderByCreatedAtDesc();
//     }

//     @PatchMapping("/admin/contact/{id}")
//     public ContactMessage update(@PathVariable String id, @Valid @RequestBody AdminUpdateRequest request) {
//         ContactMessage m = messages.findById(id)
//                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));
//         if (request.status() != null && !request.status().isBlank()) {
//             String status = request.status().trim().toUpperCase();
//             if (!STATUSES.contains(status))
//                 throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid message status");
//             m.setStatus(status);
//         }
//         boolean newReply = false;
//         if (request.adminNote() != null) {
//             String note = request.adminNote().trim();
//             newReply = !note.isEmpty() && !note.equals(m.getAdminNote());
//             m.setAdminNote(note);
//         }
//         m.setUpdatedAt(Instant.now());
//         ContactMessage saved = messages.save(m);
//         if (newReply) {
//             notifications.toUser(saved.getUserEmail(), "CONTACT", "Reply from Indo Campas",
//                     saved.getAdminNote(), saved.getId());
//         }
//         return saved;
//     }

//     @DeleteMapping("/admin/contact/{id}")
//     @ResponseStatus(HttpStatus.NO_CONTENT)
//     public void delete(@PathVariable String id) {
//         if (!messages.existsById(id))
//             throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found");
//         messages.deleteById(id);
//     }
// }

package com.indocampas.indoestate.contact.controller;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.contact.dto.ContactMessage;
import com.indocampas.indoestate.contact.dto.ThreadReply;
import com.indocampas.indoestate.contact.repository.ContactMessageRepository;
import com.indocampas.indoestate.notifications.NotificationService;
import com.indocampas.indoestate.users.repository.UserRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/v1")
public class ContactController {

    private static final Set<String> STATUSES = Set.of("NEW", "READ", "REPLIED", "CLOSED");
    private static final int MAX_REPLIES = 200;

    private final ContactMessageRepository messages;
    private final NotificationService notifications;
    private final UserRepository users;

    public ContactController(ContactMessageRepository messages, NotificationService notifications,
            UserRepository users) {
        this.messages = messages;
        this.notifications = notifications;
        this.users = users;
    }

    public record ContactRequest(
            @NotBlank @Size(max = 150) String subject,
            @NotBlank @Size(min = 10, max = 3000) String message) {
    }

    /** Admin can change the status and keep an internal note (not shown to the user). */
    public record AdminUpdateRequest(String status, @Size(max = 2000) String adminNote) {
    }

    /** A reply in the conversation, sent by the user or by the admin. */
    public record ReplyRequest(@NotBlank @Size(max = 2000) String message) {
    }

    /** What the app user is allowed to see. The internal admin note is left out. */
    public record UserView(
            String id,
            String subject,
            String message,
            String status,
            List<ThreadReply> replies,
            Instant createdAt,
            Instant updatedAt) {
        static UserView of(ContactMessage m) {
            return new UserView(m.getId(), m.getSubject(), m.getMessage(), m.getStatus(), m.getReplies(),
                    m.getCreatedAt(), m.getUpdatedAt());
        }
    }

    @PostMapping("/contact")
    @ResponseStatus(HttpStatus.CREATED)
    public UserView send(@Valid @RequestBody ContactRequest request, @AuthenticationPrincipal Jwt jwt) {
        ContactMessage m = new ContactMessage();
        m.setUserEmail(jwt.getSubject());
        m.setUserName(jwt.getClaimAsString("name"));
        users.findByEmail(jwt.getSubject()).ifPresent(u -> {
            if (u.getFullName() != null && !u.getFullName().isBlank())
                m.setUserName(u.getFullName());
            m.setUserMobile(u.getMobile());
        });
        List<String> roles = jwt.getClaimAsStringList("roles");
        m.setUserRole(roles != null && roles.contains("SELLER") ? "SELLER" : "BUYER");
        m.setSubject(request.subject().trim());
        m.setMessage(request.message().trim());
        m.setStatus("NEW");
        Instant now = Instant.now();
        m.setCreatedAt(now);
        m.setUpdatedAt(now);
        ContactMessage saved = messages.save(m);

        notifications.toAdmins("CONTACT", "New contact message",
                who(saved) + ": " + saved.getSubject(), saved.getId());
        notifications.toUser(jwt.getSubject(), "CONTACT", "Message sent",
                "We received your message \"" + saved.getSubject() + "\" and will get back to you.",
                saved.getId());
        return UserView.of(saved);
    }

    @GetMapping("/contact/mine")
    public List<UserView> mine(@AuthenticationPrincipal Jwt jwt) {
        return messages.findByUserEmailOrderByCreatedAtDesc(jwt.getSubject()).stream().map(UserView::of).toList();
    }

    /** One conversation, used when the user opens it from a notification. */
    @GetMapping("/contact/{id}")
    public UserView one(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        return UserView.of(owned(id, jwt));
    }

    /** The user answers the admin. The admins are notified and the message is reopened. */
    @PostMapping("/contact/{id}/replies")
    @ResponseStatus(HttpStatus.CREATED)
    public UserView userReply(@PathVariable String id, @Valid @RequestBody ReplyRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        ContactMessage m = owned(id, jwt);
        String text = request.message().trim();
        if (text.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please type a message.");
        if (m.getReplies().size() >= MAX_REPLIES)
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This conversation is too long. Please start a new message.");

        m.getReplies().add(ThreadReply.of(ThreadReply.USER, text));
        m.setStatus("NEW");
        m.setUpdatedAt(Instant.now());
        ContactMessage saved = messages.save(m);

        notifications.toAdmins("CONTACT", "New reply from " + who(saved),
                saved.getSubject() + ": " + preview(text), saved.getId());
        return UserView.of(saved);
    }

    @GetMapping("/admin/contact")
    public List<ContactMessage> all() {
        return messages.findAllByOrderByCreatedAtDesc();
    }

    @GetMapping("/admin/contact/{id}")
    public ContactMessage adminOne(@PathVariable String id) {
        return find(id);
    }

    /** Status and internal note only. Replies go through {@link #adminReply}. */
    @PatchMapping("/admin/contact/{id}")
    public ContactMessage update(@PathVariable String id, @Valid @RequestBody AdminUpdateRequest request) {
        ContactMessage m = find(id);
        if (request.status() != null && !request.status().isBlank()) {
            String status = request.status().trim().toUpperCase();
            if (!STATUSES.contains(status))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid message status");
            m.setStatus(status);
        }
        if (request.adminNote() != null)
            m.setAdminNote(request.adminNote().trim());
        m.setUpdatedAt(Instant.now());
        return messages.save(m);
    }

    /** The admin answers the user. The user gets a notification that opens this conversation. */
    @PostMapping("/admin/contact/{id}/replies")
    @ResponseStatus(HttpStatus.CREATED)
    public ContactMessage adminReply(@PathVariable String id, @Valid @RequestBody ReplyRequest request) {
        ContactMessage m = find(id);
        String text = request.message().trim();
        if (text.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please type a reply.");
        if (m.getReplies().size() >= MAX_REPLIES)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This conversation is too long.");

        m.getReplies().add(ThreadReply.of(ThreadReply.ADMIN, text));
        m.setStatus("REPLIED");
        m.setUpdatedAt(Instant.now());
        ContactMessage saved = messages.save(m);

        notifications.toUser(saved.getUserEmail(), "CONTACT", "Reply from Indo Campas", preview(text),
                saved.getId());
        return saved;
    }

    @DeleteMapping("/admin/contact/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        if (!messages.existsById(id))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found");
        messages.deleteById(id);
    }

    private ContactMessage find(String id) {
        return messages.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));
    }

    private ContactMessage owned(String id, Jwt jwt) {
        ContactMessage m = find(id);
        String email = jwt.getSubject();
        if (email == null || m.getUserEmail() == null || !m.getUserEmail().equalsIgnoreCase(email)) {
            // Same answer as "missing" so ids of other people's messages are not revealed.
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found");
        }
        return m;
    }

    private static String who(ContactMessage m) {
        return m.getUserName() == null || m.getUserName().isBlank() ? m.getUserEmail() : m.getUserName();
    }

    private static String preview(String text) {
        String t = text.replaceAll("\\s+", " ").trim();
        return t.length() <= 140 ? t : t.substring(0, 137) + "...";
    }
}
