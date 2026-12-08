// package com.indocampas.indoestate.workflows.controller;

// import java.time.Instant;
// import java.time.LocalDate;
// import java.util.List;
// import java.util.Locale;
// import java.util.Set;

// import org.springframework.http.HttpStatus;
// import org.springframework.security.core.annotation.AuthenticationPrincipal;
// import org.springframework.security.oauth2.jwt.Jwt;
// import org.springframework.web.bind.annotation.DeleteMapping;
// import org.springframework.web.bind.annotation.GetMapping;
// import org.springframework.web.bind.annotation.PatchMapping;
// import org.springframework.web.bind.annotation.PathVariable;
// import org.springframework.web.bind.annotation.PostMapping;
// import org.springframework.web.bind.annotation.PutMapping;
// import org.springframework.web.bind.annotation.RequestBody;
// import org.springframework.web.bind.annotation.RequestMapping;
// import org.springframework.web.bind.annotation.ResponseStatus;
// import org.springframework.web.bind.annotation.RestController;
// import org.springframework.web.server.ResponseStatusException;

// import com.indocampas.indoestate.notifications.NotificationService;
// import com.indocampas.indoestate.properties.model.Property;
// import com.indocampas.indoestate.properties.repository.PropertyRepository;
// import com.indocampas.indoestate.users.model.User;
// import com.indocampas.indoestate.users.repository.UserRepository;
// import com.indocampas.indoestate.workflows.model.WorkflowRecord;
// import com.indocampas.indoestate.workflows.repository.WorkflowRecordRepository;

// import jakarta.validation.Valid;
// import jakarta.validation.constraints.Min;
// import jakarta.validation.constraints.NotBlank;
// import jakarta.validation.constraints.NotNull;
// import jakarta.validation.constraints.Size;

// @RestController
// @RequestMapping("/api/v1")
// public class WorkflowController {

//         private static final Set<String> ENQUIRY = Set.of("OPEN", "CONTACTED", "CONVERTED", "CLOSED");
//         private static final Set<String> VISIT = Set.of("REQUESTED", "SCHEDULED", "CONFIRMED", "COMPLETED",
//                         "CANCELLED");
//         private static final List<String> STAGES = List.of("ENQUIRY_SENT", "SELLER_CONTACTED", "SITE_VISIT_SCHEDULED",
//                         "SITE_VISIT_COMPLETED", "OFFER_SUBMITTED", "OFFER_ACCEPTED", "DUE_DILIGENCE",
//                         "AGREEMENT_PROCESS",
//                         "PAYMENT_PROCESS", "REGISTRATION_PROCESS", "PURCHASE_COMPLETED");

//         private final WorkflowRecordRepository records;
//         private final NotificationService notifications;
//         private final PropertyRepository properties;
//         private final UserRepository users;

//         public WorkflowController(WorkflowRecordRepository records, NotificationService notifications,
//                         PropertyRepository properties, UserRepository users) {
//                 this.records = records;
//                 this.notifications = notifications;
//                 this.properties = properties;
//                 this.users = users;
//         }

//         public record EnquiryRequest(
//                         @NotBlank String propertyId,
//                         String propertyTitle,
//                         @NotBlank @Size(max = 2000) String message) {
//         }

//         public record SiteVisitRequest(
//                         @NotBlank String propertyId,
//                         String propertyTitle,
//                         @NotNull LocalDate visitDate,
//                         @Size(max = 1000) String message) {
//         }

//         public record PurchaseRequest(
//                         @NotBlank String propertyId,
//                         String propertyTitle,
//                         @Min(1) long offerAmount,
//                         @Size(max = 1000) String message) {
//         }

//         public record StatusRequest(@NotBlank String status, @Size(max = 2000) String adminRemarks) {
//         }

//         public record AdminRequest(
//                         String userEmail,
//                         String propertyId,
//                         String propertyTitle,
//                         @Size(max = 2000) String message,
//                         String status,
//                         @Size(max = 2000) String adminRemarks,
//                         LocalDate requestedDate,
//                         @Size(max = 40) String visitTime,
//                         Long amount) {
//         }

//         @PostMapping("/enquiries")
//         @ResponseStatus(HttpStatus.CREATED)
//         public WorkflowRecord createEnquiry(@Valid @RequestBody EnquiryRequest request,
//                         @AuthenticationPrincipal Jwt jwt) {
//                 Property property = livePropertyOf(request.propertyId(), jwt);
//                 WorkflowRecord record = base("ENQUIRY", property, request.propertyTitle(), jwt);
//                 record.setMessage(request.message().trim());
//                 record.setStatus("OPEN");
//                 WorkflowRecord saved = records.save(record);
//                 trackPurchase(jwt, property, "ENQUIRY_SENT", null);
//                 announce(saved, "ENQUIRY", "New enquiry", " sent an enquiry for ", "Enquiry sent", jwt);
//                 return saved;
//         }

//         @GetMapping("/enquiries/mine")
//         public List<WorkflowRecord> myEnquiries(@AuthenticationPrincipal Jwt jwt) {
//                 return records.findByKindAndUserEmailOrderByCreatedAtDesc("ENQUIRY", jwt.getSubject());
//         }

//         @PostMapping("/site-visits")
//         @ResponseStatus(HttpStatus.CREATED)
//         public WorkflowRecord createVisit(@Valid @RequestBody SiteVisitRequest request,
//                         @AuthenticationPrincipal Jwt jwt) {
//                 Property property = livePropertyOf(request.propertyId(), jwt);
//                 WorkflowRecord record = base("SITE_VISIT", property, request.propertyTitle(), jwt);
//                 record.setRequestedDate(request.visitDate());
//                 record.setMessage(request.message());
//                 record.setStatus("REQUESTED");
//                 WorkflowRecord saved = records.save(record);
//                 trackPurchase(jwt, property, "ENQUIRY_SENT", null);
//                 announce(saved, "SITE_VISIT", "Site visit requested", " requested a site visit for ",
//                                 "Site visit requested", jwt);
//                 return saved;
//         }

//         @GetMapping("/site-visits/mine")
//         public List<WorkflowRecord> myVisits(@AuthenticationPrincipal Jwt jwt) {
//                 return records.findByKindAndUserEmailOrderByCreatedAtDesc("SITE_VISIT", jwt.getSubject());
//         }

//         @PostMapping("/purchases")
//         @ResponseStatus(HttpStatus.CREATED)
//         public WorkflowRecord createPurchase(@Valid @RequestBody PurchaseRequest request,
//                         @AuthenticationPrincipal Jwt jwt) {
//                 Property property = livePropertyOf(request.propertyId(), jwt);
//                 WorkflowRecord saved = trackPurchase(jwt, property, "OFFER_SUBMITTED", request.offerAmount());
//                 if (request.message() != null && !request.message().isBlank()) {
//                         saved.setMessage(request.message().trim());
//                         saved = records.save(saved);
//                 }
//                 announce(saved, "PURCHASE", "Offer submitted", " made an offer on ", "Offer submitted", jwt);
//                 return saved;
//         }

//         @GetMapping("/purchases/mine")
//         public List<WorkflowRecord> myPurchases(@AuthenticationPrincipal Jwt jwt) {
//                 return records.findByKindAndUserEmailOrderByCreatedAtDesc("PURCHASE", jwt.getSubject());
//         }

//         @GetMapping("/admin/enquiries")
//         public List<WorkflowRecord> allEnquiries() {
//                 return records.findByKindOrderByCreatedAtDesc("ENQUIRY");
//         }

//         @GetMapping("/admin/site-visits")
//         public List<WorkflowRecord> allVisits() {
//                 return records.findByKindOrderByCreatedAtDesc("SITE_VISIT");
//         }

//         @GetMapping("/admin/purchases")
//         public List<WorkflowRecord> allPurchases() {
//                 return records.findByKindOrderByCreatedAtDesc("PURCHASE");
//         }

//         @PostMapping("/admin/enquiries")
//         @ResponseStatus(HttpStatus.CREATED)
//         public WorkflowRecord createAdminEnquiry(@Valid @RequestBody AdminRequest r) {
//                 return adminCreate("ENQUIRY", r);
//         }

//         @PostMapping("/admin/site-visits")
//         @ResponseStatus(HttpStatus.CREATED)
//         public WorkflowRecord createAdminVisit(@Valid @RequestBody AdminRequest r) {
//                 return adminCreate("SITE_VISIT", r);
//         }

//         @PostMapping("/admin/purchases")
//         @ResponseStatus(HttpStatus.CREATED)
//         public WorkflowRecord createAdminPurchase(@Valid @RequestBody AdminRequest r) {
//                 return adminCreate("PURCHASE", r);
//         }

//         @PutMapping("/admin/enquiries/{id}")
//         public WorkflowRecord updateAdminEnquiry(@PathVariable String id, @Valid @RequestBody AdminRequest r) {
//                 return adminUpdate("ENQUIRY", id, r);
//         }

//         @PutMapping("/admin/site-visits/{id}")
//         public WorkflowRecord updateAdminVisit(@PathVariable String id, @Valid @RequestBody AdminRequest r) {
//                 return adminUpdate("SITE_VISIT", id, r);
//         }

//         @PutMapping("/admin/purchases/{id}")
//         public WorkflowRecord updateAdminPurchase(@PathVariable String id, @Valid @RequestBody AdminRequest r) {
//                 return adminUpdate("PURCHASE", id, r);
//         }

//         @PatchMapping("/admin/workflows/{id}/status")
//         public WorkflowRecord updateStatus(@PathVariable String id, @Valid @RequestBody StatusRequest request) {
//                 WorkflowRecord record = find(id, null);
//                 AdminRequest r = new AdminRequest(null, null, null, null, request.status(), request.adminRemarks(),
//                                 null, null, null);
//                 return adminUpdate(record.getKind(), id, r);
//         }

//         @DeleteMapping("/admin/enquiries/{id}")
//         @ResponseStatus(HttpStatus.NO_CONTENT)
//         public void deleteAdminEnquiry(@PathVariable String id) {
//                 records.delete(find(id, "ENQUIRY"));
//         }

//         @DeleteMapping("/admin/site-visits/{id}")
//         @ResponseStatus(HttpStatus.NO_CONTENT)
//         public void deleteAdminVisit(@PathVariable String id) {
//                 records.delete(find(id, "SITE_VISIT"));
//         }

//         @DeleteMapping("/admin/site-visits")
//         @ResponseStatus(HttpStatus.NO_CONTENT)
//         public void deleteAllAdminVisits() {
//                 records.deleteByKind("SITE_VISIT");
//         }

//         @DeleteMapping("/admin/purchases/{id}")
//         @ResponseStatus(HttpStatus.NO_CONTENT)
//         public void deleteAdminPurchase(@PathVariable String id) {
//                 records.delete(find(id, "PURCHASE"));
//         }

//         private WorkflowRecord adminCreate(String kind, AdminRequest r) {
//                 String email = clean(r.userEmail()).toLowerCase(Locale.ROOT);
//                 if (email.isEmpty()) {
//                         throw bad("Choose the customer (email address).");
//                 }
//                 User user = users.findByEmail(email).orElseThrow(() -> bad("No customer found with this email."));
//                 if (clean(r.propertyId()).isEmpty()) {
//                         throw bad("Choose a property.");
//                 }
//                 Property property = properties.findById(r.propertyId().trim()).orElse(null);
//                 String title = !clean(r.propertyTitle()).isEmpty() ? r.propertyTitle().trim()
//                                 : property != null ? property.getTitle() : "";
//                 if (title.isEmpty()) {
//                         throw bad("Property not found.");
//                 }

//                 WorkflowRecord rec = new WorkflowRecord();
//                 rec.setKind(kind);
//                 rec.setUserEmail(user.getEmail());
//                 rec.setUserName(user.getFullName());
//                 rec.setUserMobile(user.getMobile());
//                 rec.setPropertyId(r.propertyId().trim());
//                 rec.setPropertyTitle(title);
//                 rec.setMessage(clean(r.message()));
//                 rec.setAdminRemarks(clean(r.adminRemarks()));
//                 rec.setAmount(r.amount());
//                 rec.setRequestedDate(r.requestedDate());
//                 rec.setVisitTime(clean(r.visitTime()));
//                 Instant now = Instant.now();
//                 rec.setCreatedAt(now);
//                 rec.setUpdatedAt(now);

//                 if ("ENQUIRY".equals(kind) && rec.getMessage().isEmpty()) {
//                         throw bad("Message is required.");
//                 }
//                 if ("SITE_VISIT".equals(kind) && r.requestedDate() == null) {
//                         throw bad("Choose the visit date.");
//                 }
//                 String status = validStatus(kind, r.status(), defaultStatus(kind));
//                 rec.setStatus(status);
//                 if ("PURCHASE".equals(kind)) {
//                         stamp(rec, status, now);
//                 }
//                 WorkflowRecord saved = records.save(rec);
//                 notifications.toUser(saved.getUserEmail(), kind, "Update from Indo Estate",
//                                 "Our team added a " + label(kind) + " for \"" + saved.getPropertyTitle()
//                                                 + "\" to your account.",
//                                 saved.getId());
//                 return saved;
//         }

//         private WorkflowRecord adminUpdate(String kind, String id, AdminRequest r) {
//                 WorkflowRecord rec = find(id, kind);
//                 String before = rec.getStatus();
//                 if (r.propertyId() != null && !r.propertyId().isBlank()) {
//                         rec.setPropertyId(r.propertyId().trim());
//                 }
//                 if (r.propertyTitle() != null && !r.propertyTitle().isBlank()) {
//                         rec.setPropertyTitle(r.propertyTitle().trim());
//                 }
//                 if (r.message() != null) {
//                         rec.setMessage(r.message().trim());
//                 }
//                 if (r.adminRemarks() != null) {
//                         rec.setAdminRemarks(r.adminRemarks().trim());
//                 }
//                 if (r.requestedDate() != null) {
//                         rec.setRequestedDate(r.requestedDate());
//                 }
//                 if (r.visitTime() != null) {
//                         rec.setVisitTime(r.visitTime().trim());
//                 }
//                 if (r.amount() != null) {
//                         rec.setAmount(r.amount());
//                 }
//                 Instant now = Instant.now();
//                 if (r.status() != null && !r.status().isBlank()) {
//                         String status = validStatus(kind, r.status(), rec.getStatus());
//                         rec.setStatus(status);
//                         if ("PURCHASE".equals(kind)) {
//                                 stamp(rec, status, now);
//                         }
//                 }
//                 rec.setUpdatedAt(now);
//                 WorkflowRecord saved = records.save(rec);
//                 if (!saved.getStatus().equals(before)) {
//                         notifications.toUser(saved.getUserEmail(), kind, "Update on your " + label(kind),
//                                         "\"" + saved.getPropertyTitle() + "\" is now: " + pretty(saved.getStatus())
//                                                         + ".",
//                                         saved.getId());
//                 }
//                 return saved;
//         }

//         private WorkflowRecord trackPurchase(Jwt jwt, Property property, String stage, Long amount) {
//                 WorkflowRecord rec = records
//                                 .findFirstByKindAndUserEmailAndPropertyId("PURCHASE", jwt.getSubject(),
//                                                 property.getId())
//                                 .orElseGet(() -> {
//                                         WorkflowRecord created = base("PURCHASE", property, null, jwt);
//                                         created.setStatus("ENQUIRY_SENT");
//                                         created.getStageDates().put("ENQUIRY_SENT", Instant.now());
//                                         return created;
//                                 });
//                 Instant now = Instant.now();
//                 int current = Math.max(STAGES.indexOf(normalizeStage(rec.getStatus())), 0);
//                 if (STAGES.indexOf(stage) > current) {
//                         rec.setStatus(stage);
//                         rec.getStageDates().put(stage, now);
//                 }
//                 if (amount != null) {
//                         rec.setAmount(amount);
//                 }
//                 rec.setUpdatedAt(now);
//                 return records.save(rec);
//         }

//         private void stamp(WorkflowRecord rec, String status, Instant now) {
//                 String stage = normalizeStage(status);
//                 int index = STAGES.indexOf(stage);
//                 for (int i = 0; i <= index; i++) {
//                         rec.getStageDates().putIfAbsent(STAGES.get(i), now);
//                 }
//         }

//         private String normalizeStage(String status) {
//                 return "INITIATED".equals(status) ? "OFFER_SUBMITTED" : status;
//         }

//         private void announce(WorkflowRecord saved, String type, String adminTitle, String verb, String userTitle,
//                         Jwt jwt) {
//                 String who = saved.getUserName() == null || saved.getUserName().isBlank() ? jwt.getSubject()
//                                 : saved.getUserName();
//                 notifications.toAdmins(type, adminTitle, who + verb + saved.getPropertyTitle() + ".", saved.getId());
//                 notifications.toUser(jwt.getSubject(), type, userTitle,
//                                 "Our team received your request about " + saved.getPropertyTitle()
//                                                 + " and will contact you.",
//                                 saved.getId());
//         }

//         private Property livePropertyOf(String propertyId, Jwt jwt) {
//                 Property property = properties.findById(propertyId.trim())
//                                 .filter(p -> "PUBLISHED".equals(p.getStatus()) || "VERIFIED".equals(p.getStatus()))
//                                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
//                                                 "Property not found."));
//                 if (jwt.getSubject().equalsIgnoreCase(property.getSellerEmail())) {
//                         throw new ResponseStatusException(HttpStatus.CONFLICT,
//                                         "You cannot send a request for your own property.");
//                 }
//                 return property;
//         }

//         private WorkflowRecord base(
//                         String kind,
//                         Property property,
//                         String titleOverride,
//                         Jwt jwt) {

//                 WorkflowRecord record = new WorkflowRecord();

//                 record.setKind(kind);
//                 record.setPropertyId(property.getId());
//                 record.setPropertyTitle(
//                                 titleOverride != null && !titleOverride.isBlank()
//                                                 ? titleOverride.trim()
//                                                 : property.getTitle());

//                 record.setUserEmail(jwt.getSubject());

//                 record.setUserName(jwt.getClaimAsString("name"));

//                 users.findByEmail(jwt.getSubject()).ifPresent(user -> {
//                         if (user.getFullName() != null && !user.getFullName().isBlank()) {
//                                 record.setUserName(user.getFullName());
//                         }

//                         record.setUserMobile(user.getMobile());
//                 });

//                 Instant now = Instant.now();
//                 record.setCreatedAt(now);
//                 record.setUpdatedAt(now);

//                 return record;
//         }

//         private WorkflowRecord find(String id, String kind) {
//                 WorkflowRecord record = records.findById(id)
//                                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
//                                                 "Record not found."));
//                 if (kind != null && !kind.equals(record.getKind())) {
//                         throw bad("This record is not a " + label(kind) + ".");
//                 }
//                 return record;
//         }

//         private String validStatus(String kind, String raw, String fallback) {
//                 String status = raw == null || raw.isBlank() ? fallback : raw.trim().toUpperCase(Locale.ROOT);
//                 boolean ok = switch (kind) {
//                         case "ENQUIRY" -> ENQUIRY.contains(status);
//                         case "SITE_VISIT" -> VISIT.contains(status);
//                         default -> STAGES.contains(status) || "INITIATED".equals(status);
//                 };
//                 if (!ok) {
//                         throw bad("Invalid status for this " + label(kind) + ".");
//                 }
//                 return status;
//         }

//         private String defaultStatus(String kind) {
//                 return switch (kind) {
//                         case "ENQUIRY" -> "OPEN";
//                         case "SITE_VISIT" -> "REQUESTED";
//                         default -> "ENQUIRY_SENT";
//                 };
//         }

//         private String label(String kind) {
//                 return switch (kind) {
//                         case "ENQUIRY" -> "enquiry";
//                         case "SITE_VISIT" -> "site visit";
//                         default -> "purchase";
//                 };
//         }

//         private String pretty(String status) {
//                 String s = status.replace('_', ' ').toLowerCase(Locale.ROOT);
//                 return Character.toUpperCase(s.charAt(0)) + s.substring(1);
//         }

//         private String clean(String value) {
//                 return value == null ? "" : value.trim();
//         }

//         private ResponseStatusException bad(String message) {
//                 return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
//         }
// }

package com.indocampas.indoestate.workflows.controller;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.notifications.NotificationService;
import com.indocampas.indoestate.properties.model.Property;
import com.indocampas.indoestate.properties.repository.PropertyRepository;
import com.indocampas.indoestate.users.model.User;
import com.indocampas.indoestate.users.repository.UserRepository;
import com.indocampas.indoestate.workflows.model.WorkflowRecord;
import com.indocampas.indoestate.workflows.repository.WorkflowRecordRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/v1")
public class WorkflowController {

        private static final Set<String> ENQUIRY = Set.of("OPEN", "CONTACTED", "CONVERTED", "CLOSED");
        private static final Set<String> VISIT = Set.of("REQUESTED", "SCHEDULED", "CONFIRMED", "COMPLETED",
                        "CANCELLED");
        private static final List<String> STAGES = List.of("ENQUIRY_SENT", "SELLER_CONTACTED", "SITE_VISIT_SCHEDULED",
                        "SITE_VISIT_COMPLETED", "OFFER_SUBMITTED", "OFFER_ACCEPTED", "DUE_DILIGENCE",
                        "AGREEMENT_PROCESS",
                        "PAYMENT_PROCESS", "REGISTRATION_PROCESS", "PURCHASE_COMPLETED");

        private final WorkflowRecordRepository records;
        private final NotificationService notifications;
        private final PropertyRepository properties;
        private final UserRepository users;

        public WorkflowController(WorkflowRecordRepository records, NotificationService notifications,
                        PropertyRepository properties, UserRepository users) {
                this.records = records;
                this.notifications = notifications;
                this.properties = properties;
                this.users = users;
        }

        public record EnquiryRequest(
                        @NotBlank String propertyId,
                        String propertyTitle,
                        @NotBlank @Size(max = 2000) String message,
                        @Pattern(regexp = "^$|^[6-9]\\d{9}$") String phone) {
        }

        public record SiteVisitRequest(
                        @NotBlank String propertyId,
                        String propertyTitle,
                        @NotNull LocalDate visitDate,
                        @Size(max = 1000) String message) {
        }

        public record PurchaseRequest(
                        @NotBlank String propertyId,
                        String propertyTitle,
                        @Min(1) long offerAmount,
                        @Size(max = 1000) String message) {
        }

        public record StatusRequest(@NotBlank String status, @Size(max = 2000) String adminRemarks) {
        }

        public record AdminRequest(
                        String userEmail,
                        String propertyId,
                        String propertyTitle,
                        @Size(max = 2000) String message,
                        String status,
                        @Size(max = 2000) String adminRemarks,
                        LocalDate requestedDate,
                        @Size(max = 40) String visitTime,
                        Long amount) {
        }

        @PostMapping("/enquiries")
        @ResponseStatus(HttpStatus.CREATED)
        public WorkflowRecord createEnquiry(@Valid @RequestBody EnquiryRequest request,
                        @AuthenticationPrincipal Jwt jwt) {
                Property property = livePropertyOf(request.propertyId(), jwt);
                WorkflowRecord record = base("ENQUIRY", property, request.propertyTitle(), jwt);
                record.setMessage(request.message().trim());
                if ((record.getUserMobile() == null || record.getUserMobile().isBlank())
                                && request.phone() != null && !request.phone().isBlank()) {
                        record.setUserMobile(request.phone().trim());
                }
                record.setStatus("OPEN");
                WorkflowRecord saved = records.save(record);
                trackPurchase(jwt, property, "ENQUIRY_SENT", null);
                announce(saved, "ENQUIRY", "New enquiry", " sent an enquiry for ", "Enquiry sent", jwt);
                return saved;
        }

        @GetMapping("/enquiries/mine")
        public List<WorkflowRecord> myEnquiries(@AuthenticationPrincipal Jwt jwt) {
                return records.findByKindAndUserEmailOrderByCreatedAtDesc("ENQUIRY", jwt.getSubject());
        }

        @PostMapping("/site-visits")
        @ResponseStatus(HttpStatus.CREATED)
        public WorkflowRecord createVisit(@Valid @RequestBody SiteVisitRequest request,
                        @AuthenticationPrincipal Jwt jwt) {
                Property property = livePropertyOf(request.propertyId(), jwt);
                WorkflowRecord record = base("SITE_VISIT", property, request.propertyTitle(), jwt);
                record.setRequestedDate(request.visitDate());
                record.setMessage(request.message());
                record.setStatus("REQUESTED");
                WorkflowRecord saved = records.save(record);
                trackPurchase(jwt, property, "ENQUIRY_SENT", null);
                announce(saved, "SITE_VISIT", "Site visit requested", " requested a site visit for ",
                                "Site visit requested", jwt);
                return saved;
        }

        @GetMapping("/site-visits/mine")
        public List<WorkflowRecord> myVisits(@AuthenticationPrincipal Jwt jwt) {
                return records.findByKindAndUserEmailOrderByCreatedAtDesc("SITE_VISIT", jwt.getSubject());
        }

        @PostMapping("/purchases")
        @ResponseStatus(HttpStatus.CREATED)
        public WorkflowRecord createPurchase(@Valid @RequestBody PurchaseRequest request,
                        @AuthenticationPrincipal Jwt jwt) {
                Property property = livePropertyOf(request.propertyId(), jwt);
                WorkflowRecord saved = trackPurchase(jwt, property, "OFFER_SUBMITTED", request.offerAmount());
                if (request.message() != null && !request.message().isBlank()) {
                        saved.setMessage(request.message().trim());
                        saved = records.save(saved);
                }
                announce(saved, "PURCHASE", "Offer submitted", " made an offer on ", "Offer submitted", jwt);
                return saved;
        }

        @GetMapping("/purchases/mine")
        public List<WorkflowRecord> myPurchases(@AuthenticationPrincipal Jwt jwt) {
                return records.findByKindAndUserEmailOrderByCreatedAtDesc("PURCHASE", jwt.getSubject());
        }

        @GetMapping("/admin/enquiries")
        public List<WorkflowRecord> allEnquiries() {
                return records.findByKindOrderByCreatedAtDesc("ENQUIRY");
        }

        @GetMapping("/admin/site-visits")
        public List<WorkflowRecord> allVisits() {
                return records.findByKindOrderByCreatedAtDesc("SITE_VISIT");
        }

        @GetMapping("/admin/purchases")
        public List<WorkflowRecord> allPurchases() {
                return records.findByKindOrderByCreatedAtDesc("PURCHASE");
        }

        @PostMapping("/admin/enquiries")
        @ResponseStatus(HttpStatus.CREATED)
        public WorkflowRecord createAdminEnquiry(@Valid @RequestBody AdminRequest r) {
                return adminCreate("ENQUIRY", r);
        }

        @PostMapping("/admin/site-visits")
        @ResponseStatus(HttpStatus.CREATED)
        public WorkflowRecord createAdminVisit(@Valid @RequestBody AdminRequest r) {
                return adminCreate("SITE_VISIT", r);
        }

        @PostMapping("/admin/purchases")
        @ResponseStatus(HttpStatus.CREATED)
        public WorkflowRecord createAdminPurchase(@Valid @RequestBody AdminRequest r) {
                return adminCreate("PURCHASE", r);
        }

        @PutMapping("/admin/enquiries/{id}")
        public WorkflowRecord updateAdminEnquiry(@PathVariable String id, @Valid @RequestBody AdminRequest r) {
                return adminUpdate("ENQUIRY", id, r);
        }

        @PutMapping("/admin/site-visits/{id}")
        public WorkflowRecord updateAdminVisit(@PathVariable String id, @Valid @RequestBody AdminRequest r) {
                return adminUpdate("SITE_VISIT", id, r);
        }

        @PutMapping("/admin/purchases/{id}")
        public WorkflowRecord updateAdminPurchase(@PathVariable String id, @Valid @RequestBody AdminRequest r) {
                return adminUpdate("PURCHASE", id, r);
        }

        @PatchMapping("/admin/workflows/{id}/status")
        public WorkflowRecord updateStatus(@PathVariable String id, @Valid @RequestBody StatusRequest request) {
                WorkflowRecord record = find(id, null);
                AdminRequest r = new AdminRequest(null, null, null, null, request.status(), request.adminRemarks(),
                                null, null, null);
                return adminUpdate(record.getKind(), id, r);
        }

        @DeleteMapping("/admin/enquiries/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        public void deleteAdminEnquiry(@PathVariable String id) {
                records.delete(find(id, "ENQUIRY"));
        }

        @DeleteMapping("/admin/site-visits/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        public void deleteAdminVisit(@PathVariable String id) {
                records.delete(find(id, "SITE_VISIT"));
        }

        @DeleteMapping("/admin/site-visits")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        public void deleteAllAdminVisits() {
                records.deleteByKind("SITE_VISIT");
        }

        @DeleteMapping("/admin/purchases/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        public void deleteAdminPurchase(@PathVariable String id) {
                records.delete(find(id, "PURCHASE"));
        }

        private WorkflowRecord adminCreate(String kind, AdminRequest r) {
                String email = clean(r.userEmail()).toLowerCase(Locale.ROOT);
                if (email.isEmpty()) {
                        throw bad("Choose the customer (email address).");
                }
                User user = users.findByEmail(email).orElseThrow(() -> bad("No customer found with this email."));
                if (clean(r.propertyId()).isEmpty()) {
                        throw bad("Choose a property.");
                }
                Property property = properties.findById(r.propertyId().trim()).orElse(null);
                String title = !clean(r.propertyTitle()).isEmpty() ? r.propertyTitle().trim()
                                : property != null ? property.getTitle() : "";
                if (title.isEmpty()) {
                        throw bad("Property not found.");
                }

                WorkflowRecord rec = new WorkflowRecord();
                rec.setKind(kind);
                rec.setUserEmail(user.getEmail());
                rec.setUserName(user.getFullName());
                rec.setUserMobile(user.getMobile());
                rec.setPropertyId(r.propertyId().trim());
                rec.setPropertyTitle(title);
                rec.setMessage(clean(r.message()));
                rec.setAdminRemarks(clean(r.adminRemarks()));
                rec.setAmount(r.amount());
                rec.setRequestedDate(r.requestedDate());
                rec.setVisitTime(clean(r.visitTime()));
                Instant now = Instant.now();
                rec.setCreatedAt(now);
                rec.setUpdatedAt(now);

                if ("ENQUIRY".equals(kind) && rec.getMessage().isEmpty()) {
                        throw bad("Message is required.");
                }
                if ("SITE_VISIT".equals(kind) && r.requestedDate() == null) {
                        throw bad("Choose the visit date.");
                }
                String status = validStatus(kind, r.status(), defaultStatus(kind));
                rec.setStatus(status);
                if ("PURCHASE".equals(kind)) {
                        stamp(rec, status, now);
                }
                WorkflowRecord saved = records.save(rec);
                notifications.toUser(saved.getUserEmail(), kind, "Update from Indo Estate",
                                "Our team added a " + label(kind) + " for \"" + saved.getPropertyTitle()
                                                + "\" to your account.",
                                saved.getId());
                return saved;
        }

        private WorkflowRecord adminUpdate(String kind, String id, AdminRequest r) {
                WorkflowRecord rec = find(id, kind);
                String before = rec.getStatus();
                if (r.propertyId() != null && !r.propertyId().isBlank()) {
                        rec.setPropertyId(r.propertyId().trim());
                }
                if (r.propertyTitle() != null && !r.propertyTitle().isBlank()) {
                        rec.setPropertyTitle(r.propertyTitle().trim());
                }
                if (r.message() != null) {
                        rec.setMessage(r.message().trim());
                }
                if (r.adminRemarks() != null) {
                        rec.setAdminRemarks(r.adminRemarks().trim());
                }
                if (r.requestedDate() != null) {
                        rec.setRequestedDate(r.requestedDate());
                }
                if (r.visitTime() != null) {
                        rec.setVisitTime(r.visitTime().trim());
                }
                if (r.amount() != null) {
                        rec.setAmount(r.amount());
                }
                Instant now = Instant.now();
                if (r.status() != null && !r.status().isBlank()) {
                        String status = validStatus(kind, r.status(), rec.getStatus());
                        rec.setStatus(status);
                        if ("PURCHASE".equals(kind)) {
                                stamp(rec, status, now);
                        }
                }
                rec.setUpdatedAt(now);
                WorkflowRecord saved = records.save(rec);
                if (!saved.getStatus().equals(before)) {
                        notifications.toUser(saved.getUserEmail(), kind, "Update on your " + label(kind),
                                        "\"" + saved.getPropertyTitle() + "\" is now: " + pretty(saved.getStatus())
                                                        + ".",
                                        saved.getId());
                }
                return saved;
        }

        private WorkflowRecord trackPurchase(Jwt jwt, Property property, String stage, Long amount) {
                WorkflowRecord rec = records
                                .findFirstByKindAndUserEmailAndPropertyId("PURCHASE", jwt.getSubject(),
                                                property.getId())
                                .orElseGet(() -> {
                                        WorkflowRecord created = base("PURCHASE", property, null, jwt);
                                        created.setStatus("ENQUIRY_SENT");
                                        created.getStageDates().put("ENQUIRY_SENT", Instant.now());
                                        return created;
                                });
                Instant now = Instant.now();
                int current = Math.max(STAGES.indexOf(normalizeStage(rec.getStatus())), 0);
                if (STAGES.indexOf(stage) > current) {
                        rec.setStatus(stage);
                        rec.getStageDates().put(stage, now);
                }
                if (amount != null) {
                        rec.setAmount(amount);
                }
                rec.setUpdatedAt(now);
                return records.save(rec);
        }

        private void stamp(WorkflowRecord rec, String status, Instant now) {
                String stage = normalizeStage(status);
                int index = STAGES.indexOf(stage);
                for (int i = 0; i <= index; i++) {
                        rec.getStageDates().putIfAbsent(STAGES.get(i), now);
                }
        }

        private String normalizeStage(String status) {
                return "INITIATED".equals(status) ? "OFFER_SUBMITTED" : status;
        }

        private void announce(WorkflowRecord saved, String type, String adminTitle, String verb, String userTitle,
                        Jwt jwt) {
                String who = saved.getUserName() == null || saved.getUserName().isBlank() ? jwt.getSubject()
                                : saved.getUserName();
                notifications.toAdmins(type, adminTitle, who + verb + saved.getPropertyTitle() + ".", saved.getId());
                notifications.toUser(jwt.getSubject(), type, userTitle,
                                "Our team received your request about " + saved.getPropertyTitle()
                                                + " and will contact you.",
                                saved.getId());
        }

        private Property livePropertyOf(String propertyId, Jwt jwt) {
                Property property = properties.findById(propertyId.trim())
                                .filter(p -> "PUBLISHED".equals(p.getStatus()) || "VERIFIED".equals(p.getStatus()))
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                "Property not found."));
                if (jwt.getSubject().equalsIgnoreCase(property.getSellerEmail())) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT,
                                        "You cannot send a request for your own property.");
                }
                return property;
        }

        private WorkflowRecord base(
                        String kind,
                        Property property,
                        String titleOverride,
                        Jwt jwt) {

                WorkflowRecord record = new WorkflowRecord();

                record.setKind(kind);
                record.setPropertyId(property.getId());
                record.setPropertyTitle(
                                titleOverride != null && !titleOverride.isBlank()
                                                ? titleOverride.trim()
                                                : property.getTitle());

                record.setUserEmail(jwt.getSubject());

                record.setUserName(jwt.getClaimAsString("name"));

                users.findByEmail(jwt.getSubject()).ifPresent(user -> {
                        if (user.getFullName() != null && !user.getFullName().isBlank()) {
                                record.setUserName(user.getFullName());
                        }

                        record.setUserMobile(user.getMobile());
                });

                Instant now = Instant.now();
                record.setCreatedAt(now);
                record.setUpdatedAt(now);

                return record;
        }

        private WorkflowRecord find(String id, String kind) {
                WorkflowRecord record = records.findById(id)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                "Record not found."));
                if (kind != null && !kind.equals(record.getKind())) {
                        throw bad("This record is not a " + label(kind) + ".");
                }
                return record;
        }

        private String validStatus(String kind, String raw, String fallback) {
                String status = raw == null || raw.isBlank() ? fallback : raw.trim().toUpperCase(Locale.ROOT);
                boolean ok = switch (kind) {
                        case "ENQUIRY" -> ENQUIRY.contains(status);
                        case "SITE_VISIT" -> VISIT.contains(status);
                        default -> STAGES.contains(status) || "INITIATED".equals(status);
                };
                if (!ok) {
                        throw bad("Invalid status for this " + label(kind) + ".");
                }
                return status;
        }

        private String defaultStatus(String kind) {
                return switch (kind) {
                        case "ENQUIRY" -> "OPEN";
                        case "SITE_VISIT" -> "REQUESTED";
                        default -> "ENQUIRY_SENT";
                };
        }

        private String label(String kind) {
                return switch (kind) {
                        case "ENQUIRY" -> "enquiry";
                        case "SITE_VISIT" -> "site visit";
                        default -> "purchase";
                };
        }

        private String pretty(String status) {
                String s = status.replace('_', ' ').toLowerCase(Locale.ROOT);
                return Character.toUpperCase(s.charAt(0)) + s.substring(1);
        }

        private String clean(String value) {
                return value == null ? "" : value.trim();
        }

        private ResponseStatusException bad(String message) {
                return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
}
