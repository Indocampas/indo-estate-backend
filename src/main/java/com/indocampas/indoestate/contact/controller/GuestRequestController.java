package com.indocampas.indoestate.contact.controller;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.contact.dto.ContactMessage;
import com.indocampas.indoestate.contact.repository.ContactMessageRepository;
import com.indocampas.indoestate.notifications.NotificationService;
import com.indocampas.indoestate.properties.model.Property;
import com.indocampas.indoestate.properties.repository.PropertyRepository;
import com.indocampas.indoestate.workflows.model.WorkflowRecord;
import com.indocampas.indoestate.workflows.repository.WorkflowRecordRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/v1/public")
public class GuestRequestController {

    private static final Pattern PHONE = Pattern.compile("^[6-9]\\d{9}$");
    private static final int MAX_REQUESTS = 5;
    private static final Duration WINDOW = Duration.ofMinutes(10);

    private final WorkflowRecordRepository records;
    private final ContactMessageRepository messages;
    private final PropertyRepository properties;
    private final NotificationService notifications;

    private final Map<String, Deque<Instant>> hits = new ConcurrentHashMap<>();

    public GuestRequestController(WorkflowRecordRepository records, ContactMessageRepository messages,
            PropertyRepository properties, NotificationService notifications) {
        this.records = records;
        this.messages = messages;
        this.properties = properties;
        this.notifications = notifications;
    }

    public record GuestEnquiryRequest(
            @NotBlank String propertyId,
            @NotBlank @Size(min = 2, max = 100) String name,
            @NotBlank String phone,
            @NotBlank @Size(min = 5, max = 2000) String message,
            @Size(max = 0) String website) {
    }

    public record GuestContactRequest(
            @NotBlank @Size(min = 2, max = 100) String name,
            @NotBlank String phone,
            @NotBlank @Size(max = 150) String subject,
            @NotBlank @Size(min = 10, max = 3000) String message,
            @Size(max = 0) String website) {
    }

    @PostMapping("/enquiries")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> enquiry(@Valid @RequestBody GuestEnquiryRequest request,
            HttpServletRequest http) {
        throttle(http);
        String phone = normalizePhone(request.phone());

        Property property = properties.findById(request.propertyId().trim())
                .filter(p -> "PUBLISHED".equals(p.getStatus()) || "VERIFIED".equals(p.getStatus()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found."));

        Instant now = Instant.now();
        WorkflowRecord r = new WorkflowRecord();
        r.setKind("ENQUIRY");
        r.setGuest(true);
        r.setUserEmail(null);
        r.setUserName(request.name().trim());
        r.setUserMobile(phone);
        r.setPropertyId(property.getId());
        r.setPropertyTitle(property.getTitle());
        r.setMessage(request.message().trim());
        r.setStatus("OPEN");
        r.setCreatedAt(now);
        r.setUpdatedAt(now);
        WorkflowRecord saved = records.save(r);

        notifications.toAdmins("ENQUIRY", "New enquiry (guest)",
                saved.getUserName() + " (" + phone + ") sent an enquiry for " + saved.getPropertyTitle() + ".",
                saved.getId());

        return Map.of("id", saved.getId(), "message", "Enquiry received. Our team will call you shortly.");
    }

    @PostMapping("/contact")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> contact(@Valid @RequestBody GuestContactRequest request,
            HttpServletRequest http) {
        throttle(http);
        String phone = normalizePhone(request.phone());

        Instant now = Instant.now();
        ContactMessage m = new ContactMessage();
        m.setGuest(true);
        m.setUserEmail(null);
        m.setUserName(request.name().trim());
        m.setUserMobile(phone);
        m.setUserRole("GUEST");
        m.setSubject(request.subject().trim());
        m.setMessage(request.message().trim());
        m.setStatus("NEW");
        m.setCreatedAt(now);
        m.setUpdatedAt(now);
        ContactMessage saved = messages.save(m);

        notifications.toAdmins("CONTACT", "New contact message (guest)",
                saved.getUserName() + " (" + phone + "): " + saved.getSubject(), saved.getId());

        return Map.of("id", saved.getId(), "message", "Message received. We will get back to you.");
    }

    static String normalizePhone(String raw) {
        String d = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        if (d.length() == 12 && d.startsWith("91"))
            d = d.substring(2);
        if (d.length() == 11 && d.startsWith("0"))
            d = d.substring(1);
        if (!PHONE.matcher(d).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid 10-digit mobile number.");
        }
        return d;
    }

    private void throttle(HttpServletRequest http) {
        String forwarded = http.getHeader("X-Forwarded-For");
        String ip = forwarded != null && !forwarded.isBlank() ? forwarded.split(",")[0].trim()
                : http.getRemoteAddr();
        Instant now = Instant.now();
        Deque<Instant> q = hits.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && q.peekFirst().isBefore(now.minus(WINDOW)))
                q.pollFirst();
            if (q.size() >= MAX_REQUESTS) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Too many requests. Please try again in a few minutes.");
            }
            q.addLast(now);
        }
        if (hits.size() > 10_000)
            hits.clear();
    }
}