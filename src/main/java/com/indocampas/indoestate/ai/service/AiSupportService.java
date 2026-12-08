// package com.indocampas.indoestate.ai.service;

// import java.time.Instant;
// import java.util.ArrayList;
// import java.util.Collections;
// import java.util.List;
// import java.util.Set;

// import org.springframework.data.domain.PageRequest;
// import org.springframework.http.HttpStatus;
// import org.springframework.stereotype.Service;
// import org.springframework.web.server.ResponseStatusException;

// import com.indocampas.indoestate.ai.config.AiProperties;
// import com.indocampas.indoestate.ai.dto.PageView;
// import com.indocampas.indoestate.ai.model.AiChatMessage;
// import com.indocampas.indoestate.ai.repository.AiChatMessageRepository;
// import com.indocampas.indoestate.ai.dto.SupportRequest;
// import com.indocampas.indoestate.ai.dto.TicketView;
// import com.indocampas.indoestate.ai.dto.AdminTicketView;
// import com.indocampas.indoestate.ai.dto.AdminTicketUpdate;

// import com.indocampas.indoestate.ai.model.AiSupportTicket;
// import com.indocampas.indoestate.ai.repository.AiSupportRepository;
// import com.indocampas.indoestate.notifications.NotificationService;

// @Service
// public class AiSupportService {

//     private static final Set<String> STATUSES = Set.of(AiSupportTicket.OPEN, AiSupportTicket.IN_PROGRESS,
//             AiSupportTicket.RESOLVED, AiSupportTicket.CLOSED);
//     private static final int EXCERPT_MESSAGES = 6;
//     private static final int EXCERPT_CHARS = 3000;

//     private final AiSupportRepository tickets;
//     private final AiChatMessageRepository messages;
//     private final AiChatService chat;
//     private final AiMessageSanitizer sanitizer;
//     private final AiProperties properties;
//     private final NotificationService notifications;

//     public AiSupportService(AiSupportRepository tickets, AiChatMessageRepository messages, AiChatService chat,
//             AiMessageSanitizer sanitizer, AiProperties properties, NotificationService notifications) {
//         this.tickets = tickets;
//         this.messages = messages;
//         this.chat = chat;
//         this.sanitizer = sanitizer;
//         this.properties = properties;
//         this.notifications = notifications;
//     }

//     public TicketView create(AiPrincipal user, SupportRequest request) {
//         String subject = sanitizer.clean(request.subject(), 150);
//         String description = sanitizer.clean(request.description(), 2000);
//         if (subject.isBlank() || description.isBlank()) {
//             throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a subject and a description.");
//         }
//         if (tickets.countByUserIdAndStatusIn(user.userId(),
//                 List.of(AiSupportTicket.OPEN, AiSupportTicket.IN_PROGRESS)) >= properties.getMaxOpenTickets()) {
//             throw new ResponseStatusException(HttpStatus.CONFLICT,
//                     "You already have several open support requests. Please wait for the team to answer them.");
//         }

//         String sessionId = request.sessionId() == null || request.sessionId().isBlank() ? null : request.sessionId();
//         String excerpt = null;
//         String language = properties.getDefaultLanguage();
//         if (sessionId != null) {
//             var session = chat.requireOwned(user, sessionId);
//             language = session.getPreferredLanguage();
//             if (request.shareConversation() == null || request.shareConversation()) {
//                 excerpt = excerpt(user, sessionId);
//             }
//         }

//         Instant now = Instant.now();
//         AiSupportTicket t = new AiSupportTicket();
//         t.setUserId(user.userId());
//         t.setUserEmail(user.email());
//         t.setUserName(user.name());
//         t.setUserMode(user.mode());
//         t.setSessionId(sessionId);
//         t.setSubject(subject);
//         t.setDescription(description);
//         t.setConversationExcerpt(excerpt);
//         t.setLanguage(language);
//         t.setStatus(AiSupportTicket.OPEN);
//         t.setCreatedAt(now);
//         t.setUpdatedAt(now);
//         AiSupportTicket saved = tickets.save(t);

//         String who = user.name() == null || user.name().isBlank() ? user.email() : user.name();
//         notifications.toAdmins("SUPPORT", "New AI support request", who + ": " + subject, saved.getId());
//         notifications.toUser(user.email(), "SUPPORT", "Support request received",
//                 "We received your request \"" + subject + "\". The team will reply here.", saved.getId());
//         return TicketView.of(saved);
//     }

//     public TicketView getMine(AiPrincipal user, String ticketId) {
//         return TicketView.of(tickets.findByIdAndUserId(ticketId, user.userId())
//                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Support request not found.")));
//     }

//     public PageView<TicketView> listMine(AiPrincipal user, int page, int size) {
//         return PageView.of(tickets.findByUserIdOrderByCreatedAtDesc(user.userId(), pageRequest(page, size)),
//                 TicketView::of);
//     }

//     public PageView<AdminTicketView> adminList(String status, int page, int size) {
//         PageRequest pr = pageRequest(page, size);
//         String s = status == null ? "" : status.trim().toUpperCase();
//         var result = s.isEmpty() || "ALL".equals(s) ? tickets.findAllByOrderByCreatedAtDesc(pr)
//                 : tickets.findByStatusOrderByCreatedAtDesc(requireStatus(s), pr);
//         return PageView.of(result, AdminTicketView::of);
//     }

//     public AdminTicketView adminUpdate(String ticketId, AdminTicketUpdate update) {
//         AiSupportTicket t = tickets.findById(ticketId)
//                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Support request not found."));
//         boolean changed = false;
//         if (update.status() != null && !update.status().isBlank()) {
//             t.setStatus(requireStatus(update.status().trim().toUpperCase()));
//             changed = true;
//         }
//         boolean answered = false;
//         if (update.adminResponse() != null) {
//             String response = sanitizer.reply(update.adminResponse());
//             answered = !response.isBlank() && !response.equals(t.getAdminResponse());
//             t.setAdminResponse(response);
//             changed = true;
//         }
//         if (!changed) {
//             throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nothing to update.");
//         }
//         t.setUpdatedAt(Instant.now());
//         AiSupportTicket saved = tickets.save(t);
//         if (answered || update.status() != null) {
//             notifications.toUser(saved.getUserEmail(), "SUPPORT", "Support request update",
//                     "Your request \"" + saved.getSubject() + "\" is now "
//                             + saved.getStatus().replace('_', ' ').toLowerCase() + ".",
//                     saved.getId());
//         }
//         return AdminTicketView.of(saved);
//     }

//     public void adminDelete(String ticketId) {
//         if (!tickets.existsById(ticketId)) {
//             throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Support request not found.");
//         }
//         tickets.deleteById(ticketId);
//     }

//     private String excerpt(AiPrincipal user, String sessionId) {
//         var page = messages.findBySessionIdAndUserIdOrderByCreatedAtDesc(sessionId, user.userId(),
//                 PageRequest.of(0, EXCERPT_MESSAGES));
//         if (page == null || page.isEmpty()) {
//             return null;
//         }
//         List<AiChatMessage> list = new ArrayList<>(page.getContent());
//         Collections.reverse(list);
//         StringBuilder sb = new StringBuilder();
//         for (AiChatMessage m : list) {
//             sb.append(AiChatMessage.SENDER_USER.equals(m.getSender()) ? "User: " : "Assistant: ")
//                     .append(m.getMessage()).append('\n');
//         }
//         String s = sb.toString().strip();
//         return s.length() <= EXCERPT_CHARS ? s : s.substring(0, EXCERPT_CHARS);
//     }

//     private static String requireStatus(String status) {
//         if (!STATUSES.contains(status)) {
//             throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid status.");
//         }
//         return status;
//     }

//     private PageRequest pageRequest(int page, int size) {
//         return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), properties.getMaxPageSize()));
//     }
// }

package com.indocampas.indoestate.ai.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.ai.config.AiProperties;
import com.indocampas.indoestate.ai.dto.PageView;
import com.indocampas.indoestate.ai.model.AiChatMessage;
import com.indocampas.indoestate.ai.repository.AiChatMessageRepository;
import com.indocampas.indoestate.ai.dto.SupportRequest;
import com.indocampas.indoestate.ai.dto.TicketView;
import com.indocampas.indoestate.ai.dto.AdminTicketView;
import com.indocampas.indoestate.ai.dto.AdminTicketUpdate;

import com.indocampas.indoestate.ai.model.AiSupportTicket;
import com.indocampas.indoestate.ai.repository.AiSupportRepository;
import com.indocampas.indoestate.contact.dto.ThreadReply;
import com.indocampas.indoestate.notifications.NotificationService;

@Service
public class AiSupportService {

    private static final Set<String> STATUSES = Set.of(AiSupportTicket.OPEN, AiSupportTicket.IN_PROGRESS,
            AiSupportTicket.RESOLVED, AiSupportTicket.CLOSED);
    private static final int EXCERPT_MESSAGES = 6;
    private static final int EXCERPT_CHARS = 3000;
    private static final int MAX_REPLIES = 200;

    private final AiSupportRepository tickets;
    private final AiChatMessageRepository messages;
    private final AiChatService chat;
    private final AiMessageSanitizer sanitizer;
    private final AiProperties properties;
    private final NotificationService notifications;

    public AiSupportService(AiSupportRepository tickets, AiChatMessageRepository messages, AiChatService chat,
            AiMessageSanitizer sanitizer, AiProperties properties, NotificationService notifications) {
        this.tickets = tickets;
        this.messages = messages;
        this.chat = chat;
        this.sanitizer = sanitizer;
        this.properties = properties;
        this.notifications = notifications;
    }

    public TicketView create(AiPrincipal user, SupportRequest request) {
        String subject = sanitizer.clean(request.subject(), 150);
        String description = sanitizer.clean(request.description(), 2000);
        if (subject.isBlank() || description.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a subject and a description.");
        }
        if (tickets.countByUserIdAndStatusIn(user.userId(),
                List.of(AiSupportTicket.OPEN, AiSupportTicket.IN_PROGRESS)) >= properties.getMaxOpenTickets()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You already have several open support requests. Please wait for the team to answer them.");
        }

        String sessionId = request.sessionId() == null || request.sessionId().isBlank() ? null : request.sessionId();
        String excerpt = null;
        String language = properties.getDefaultLanguage();
        if (sessionId != null) {
            var session = chat.requireOwned(user, sessionId);
            language = session.getPreferredLanguage();
            if (request.shareConversation() == null || request.shareConversation()) {
                excerpt = excerpt(user, sessionId);
            }
        }

        Instant now = Instant.now();
        AiSupportTicket t = new AiSupportTicket();
        t.setUserId(user.userId());
        t.setUserEmail(user.email());
        t.setUserName(user.name());
        t.setUserMode(user.mode());
        t.setSessionId(sessionId);
        t.setSubject(subject);
        t.setDescription(description);
        t.setConversationExcerpt(excerpt);
        t.setLanguage(language);
        t.setStatus(AiSupportTicket.OPEN);
        t.setCreatedAt(now);
        t.setUpdatedAt(now);
        AiSupportTicket saved = tickets.save(t);

        String who = user.name() == null || user.name().isBlank() ? user.email() : user.name();
        notifications.toAdmins("SUPPORT", "New AI support request", who + ": " + subject, saved.getId());
        notifications.toUser(user.email(), "SUPPORT", "Support request received",
                "We received your request \"" + subject + "\". The team will reply here.", saved.getId());
        return TicketView.of(saved);
    }

    public TicketView getMine(AiPrincipal user, String ticketId) {
        return TicketView.of(tickets.findByIdAndUserId(ticketId, user.userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Support request not found.")));
    }

    public PageView<TicketView> listMine(AiPrincipal user, int page, int size) {
        return PageView.of(tickets.findByUserIdOrderByCreatedAtDesc(user.userId(), pageRequest(page, size)),
                TicketView::of);
    }

    public PageView<AdminTicketView> adminList(String status, int page, int size) {
        PageRequest pr = pageRequest(page, size);
        String s = status == null ? "" : status.trim().toUpperCase();
        var result = s.isEmpty() || "ALL".equals(s) ? tickets.findAllByOrderByCreatedAtDesc(pr)
                : tickets.findByStatusOrderByCreatedAtDesc(requireStatus(s), pr);
        return PageView.of(result, AdminTicketView::of);
    }

    public AdminTicketView adminUpdate(String ticketId, AdminTicketUpdate update) {
        AiSupportTicket t = tickets.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Support request not found."));
        boolean changed = false;
        if (update.status() != null && !update.status().isBlank()) {
            t.setStatus(requireStatus(update.status().trim().toUpperCase()));
            changed = true;
        }
        boolean answered = false;
        String response = null;
        if (update.adminResponse() != null) {
            response = sanitizer.reply(update.adminResponse());
            answered = !response.isBlank() && !response.equals(t.getAdminResponse());
            t.setAdminResponse(response);
            if (answered) {
                // The answer also becomes a message in the conversation so the user can reply to it.
                t.getReplies().add(ThreadReply.of(ThreadReply.ADMIN, response));
            }
            changed = true;
        }
        if (!changed) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nothing to update.");
        }
        t.setUpdatedAt(Instant.now());
        AiSupportTicket saved = tickets.save(t);
        if (answered) {
            notifications.toUser(saved.getUserEmail(), "SUPPORT", "Reply to your support request",
                    preview(response), saved.getId());
        } else if (update.status() != null) {
            notifications.toUser(saved.getUserEmail(), "SUPPORT", "Support request update",
                    "Your request \"" + saved.getSubject() + "\" is now "
                            + saved.getStatus().replace('_', ' ').toLowerCase() + ".",
                    saved.getId());
        }
        return AdminTicketView.of(saved);
    }

    /** The user answers the team on one of their own requests. The admins are notified. */
    public TicketView userReply(AiPrincipal user, String ticketId, String message) {
        AiSupportTicket t = tickets.findByIdAndUserId(ticketId, user.userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Support request not found."));
        // reply() keeps phone numbers and emails the user chooses to share with the team.
        String text = sanitizer.reply(message);
        if (text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please type a message.");
        }
        if (t.getReplies().size() >= MAX_REPLIES) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This conversation is too long. Please create a new support request.");
        }
        t.getReplies().add(ThreadReply.of(ThreadReply.USER, text));
        if (AiSupportTicket.RESOLVED.equals(t.getStatus()) || AiSupportTicket.CLOSED.equals(t.getStatus())) {
            t.setStatus(AiSupportTicket.OPEN);
        }
        t.setUpdatedAt(Instant.now());
        AiSupportTicket saved = tickets.save(t);

        String who = user.name() == null || user.name().isBlank() ? user.email() : user.name();
        notifications.toAdmins("SUPPORT", "New reply from " + who,
                saved.getSubject() + ": " + preview(text), saved.getId());
        return TicketView.of(saved);
    }

    /** Admin answers in the conversation. Same as filling in the admin response, but never overwritten. */
    public AdminTicketView adminReply(String ticketId, String message) {
        AiSupportTicket t = tickets.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Support request not found."));
        String text = sanitizer.reply(message);
        if (text == null || text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please type a reply.");
        }
        if (t.getReplies().size() >= MAX_REPLIES) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This conversation is too long.");
        }
        t.getReplies().add(ThreadReply.of(ThreadReply.ADMIN, text));
        t.setAdminResponse(text);
        if (AiSupportTicket.OPEN.equals(t.getStatus())) {
            t.setStatus(AiSupportTicket.IN_PROGRESS);
        }
        t.setUpdatedAt(Instant.now());
        AiSupportTicket saved = tickets.save(t);
        notifications.toUser(saved.getUserEmail(), "SUPPORT", "Reply to your support request", preview(text),
                saved.getId());
        return AdminTicketView.of(saved);
    }

    public void adminDelete(String ticketId) {
        if (!tickets.existsById(ticketId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Support request not found.");
        }
        tickets.deleteById(ticketId);
    }

    private String excerpt(AiPrincipal user, String sessionId) {
        var page = messages.findBySessionIdAndUserIdOrderByCreatedAtDesc(sessionId, user.userId(),
                PageRequest.of(0, EXCERPT_MESSAGES));
        if (page == null || page.isEmpty()) {
            return null;
        }
        List<AiChatMessage> list = new ArrayList<>(page.getContent());
        Collections.reverse(list);
        StringBuilder sb = new StringBuilder();
        for (AiChatMessage m : list) {
            sb.append(AiChatMessage.SENDER_USER.equals(m.getSender()) ? "User: " : "Assistant: ")
                    .append(m.getMessage()).append('\n');
        }
        String s = sb.toString().strip();
        return s.length() <= EXCERPT_CHARS ? s : s.substring(0, EXCERPT_CHARS);
    }

    private static String preview(String text) {
        String t = text == null ? "" : text.replaceAll("\\s+", " ").trim();
        return t.length() <= 140 ? t : t.substring(0, 137) + "...";
    }

    private static String requireStatus(String status) {
        if (!STATUSES.contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid status.");
        }
        return status;
    }

    private PageRequest pageRequest(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), properties.getMaxPageSize()));
    }
}
