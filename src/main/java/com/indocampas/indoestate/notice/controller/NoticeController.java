// package com.indocampas.indoestate.notice.controller;

// import java.time.Instant;
// import java.util.List;
// import com.indocampas.indoestate.notice.Notice;
// import com.indocampas.indoestate.notice.repository.NoticeRepository;
// import org.springframework.http.HttpStatus;
// import org.springframework.web.bind.annotation.DeleteMapping;
// import org.springframework.web.bind.annotation.GetMapping;
// import org.springframework.web.bind.annotation.PatchMapping;
// import org.springframework.web.bind.annotation.PathVariable;
// import org.springframework.web.bind.annotation.PostMapping;
// import org.springframework.web.bind.annotation.PutMapping;
// import org.springframework.web.bind.annotation.RequestBody;
// import org.springframework.web.bind.annotation.RequestMapping;
// import org.springframework.web.bind.annotation.RequestParam;
// import org.springframework.web.bind.annotation.ResponseStatus;
// import org.springframework.web.bind.annotation.RestController;
// import org.springframework.web.server.ResponseStatusException;

// import jakarta.validation.Valid;
// import jakarta.validation.constraints.Pattern;
// import jakarta.validation.constraints.Size;

// @RestController
// @RequestMapping("/api/v1")
// public class NoticeController {

//     private final NoticeRepository notices;

//     public NoticeController(NoticeRepository notices) {
//         this.notices = notices;
//     }

//     public record NoticeRequest(
//             @Size(max = 140) String title,
//             @Size(max = 4000) String message,
//             @Pattern(regexp = "^(All|Buyer|Seller)$", message = "Audience must be All, Buyer or Seller") String audience,
//             Boolean published,
//             @Size(max = 2000) String attachmentUrl,
//             @Size(max = 300) String attachmentName) {
//     }

//     public record PublishedRequest(Boolean published) {
//     }

//     @GetMapping("/notices")
//     public List<Notice> published(@RequestParam(required = false) String audience) {
//         List<Notice> list = notices.findByPublishedTrueOrderByCreatedAtDesc();
//         if (audience == null || audience.isBlank()) {
//             return list;
//         }
//         return list.stream().filter(n -> "All".equals(n.getAudience()) || audience.equals(n.getAudience())).toList();
//     }

//     @GetMapping("/admin/notices")
//     public List<Notice> all() {
//         return notices.findAllByOrderByCreatedAtDesc();
//     }

//     @PostMapping("/admin/notices")
//     @ResponseStatus(HttpStatus.CREATED)
//     public Notice create(@Valid @RequestBody NoticeRequest request) {
//         Notice n = new Notice();
//         apply(n, request);
//         n.setCreatedAt(Instant.now());
//         n.setUpdatedAt(n.getCreatedAt());
//         return notices.save(n);
//     }

//     @PutMapping("/admin/notices/{id}")
//     public Notice update(@PathVariable String id, @Valid @RequestBody NoticeRequest request) {
//         Notice n = find(id);
//         apply(n, request);
//         n.setUpdatedAt(Instant.now());
//         return notices.save(n);
//     }

//     @PatchMapping("/admin/notices/{id}/published")
//     public Notice setPublished(@PathVariable String id, @RequestBody PublishedRequest request) {
//         if (request.published() == null) {
//             throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Published status is required.");
//         }
//         Notice n = find(id);
//         n.setPublished(request.published());
//         n.setUpdatedAt(Instant.now());
//         return notices.save(n);
//     }

//     @DeleteMapping("/admin/notices/{id}")
//     @ResponseStatus(HttpStatus.NO_CONTENT)
//     public void delete(@PathVariable String id) {
//         notices.delete(find(id));
//     }

//     private Notice find(String id) {
//         return notices.findById(id)
//                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notice not found."));
//     }

//     private void apply(Notice n, NoticeRequest r) {
//         String title = clean(r.title());
//         String message = clean(r.message());
//         String attachment = clean(r.attachmentUrl());
//         if (title.isEmpty() && message.isEmpty() && attachment.isEmpty()) {
//             throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Add a title, a message or an attachment.");
//         }
//         n.setTitle(title);
//         n.setMessage(message);
//         n.setAudience(r.audience() == null ? "All" : r.audience());
//         n.setPublished(r.published() == null || r.published());
//         n.setAttachmentUrl(attachment);
//         n.setAttachmentName(attachment.isEmpty() ? "" : clean(r.attachmentName()));
//     }

//     private String clean(String value) {
//         return value == null ? "" : value.trim();
//     }
// }

package com.indocampas.indoestate.notice.controller;

import java.time.Instant;
import java.util.List;
import com.indocampas.indoestate.notice.Notice;
import com.indocampas.indoestate.notice.repository.NoticeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/v1")
public class NoticeController {

    private final NoticeRepository notices;

    private final com.indocampas.indoestate.notifications.NotificationService notifications;

    public NoticeController(NoticeRepository notices,
            com.indocampas.indoestate.notifications.NotificationService notifications) {
        this.notices = notices;
        this.notifications = notifications;
    }

    private void announce(Notice n) {
        String title = n.getTitle() == null || n.getTitle().isBlank() ? "New notice" : n.getTitle();
        String body = n.getMessage() == null || n.getMessage().isBlank() ? "Open the app to read the notice."
                : n.getMessage();
        notifications.toAudience(n.getAudience(), "NOTICE", title,
                body.length() > 160 ? body.substring(0, 157) + "..." : body, n.getId(), null);
    }

    public record NoticeRequest(
            @Size(max = 140) String title,
            @Size(max = 4000) String message,
            @Pattern(regexp = "^(All|Buyer|Seller)$", message = "Audience must be All, Buyer or Seller") String audience,
            Boolean published,
            @Size(max = 2000) String attachmentUrl,
            @Size(max = 300) String attachmentName) {
    }

    public record PublishedRequest(Boolean published) {
    }

    @GetMapping("/notices")
    public List<Notice> published(@RequestParam(required = false) String audience) {
        List<Notice> list = notices.findByPublishedTrueOrderByCreatedAtDesc();
        if (audience == null || audience.isBlank()) {
            return list;
        }
        return list.stream().filter(n -> "All".equals(n.getAudience()) || audience.equals(n.getAudience())).toList();
    }

    @GetMapping("/admin/notices")
    public List<Notice> all() {
        return notices.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping("/admin/notices")
    @ResponseStatus(HttpStatus.CREATED)
    public Notice create(@Valid @RequestBody NoticeRequest request) {
        Notice n = new Notice();
        apply(n, request);
        n.setCreatedAt(Instant.now());
        n.setUpdatedAt(n.getCreatedAt());
        Notice saved = notices.save(n);
        if (saved.isPublished())
            announce(saved);
        return saved;
    }

    @PutMapping("/admin/notices/{id}")
    public Notice update(@PathVariable String id, @Valid @RequestBody NoticeRequest request) {
        Notice n = find(id);
        boolean was = n.isPublished();
        apply(n, request);
        n.setUpdatedAt(Instant.now());
        Notice saved = notices.save(n);
        if (!was && saved.isPublished())
            announce(saved);
        return saved;
    }

    @PatchMapping("/admin/notices/{id}/published")
    public Notice setPublished(@PathVariable String id, @RequestBody PublishedRequest request) {
        if (request.published() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Published status is required.");
        }
        Notice n = find(id);
        boolean was = n.isPublished();
        n.setPublished(request.published());
        n.setUpdatedAt(Instant.now());
        Notice saved = notices.save(n);
        if (!was && saved.isPublished())
            announce(saved);
        return saved;
    }

    @DeleteMapping("/admin/notices/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        notices.delete(find(id));
    }

    private Notice find(String id) {
        return notices.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notice not found."));
    }

    private void apply(Notice n, NoticeRequest r) {
        String title = clean(r.title());
        String message = clean(r.message());
        String attachment = clean(r.attachmentUrl());
        if (title.isEmpty() && message.isEmpty() && attachment.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Add a title, a message or an attachment.");
        }
        n.setTitle(title);
        n.setMessage(message);
        n.setAudience(r.audience() == null ? "All" : r.audience());
        n.setPublished(r.published() == null || r.published());
        n.setAttachmentUrl(attachment);
        n.setAttachmentName(attachment.isEmpty() ? "" : clean(r.attachmentName()));
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
