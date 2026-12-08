// package com.indocampas.indoestate.ai.controller;

// import java.util.Map;

// import org.springframework.http.HttpStatus;
// import org.springframework.http.ResponseEntity;
// import org.springframework.security.core.annotation.AuthenticationPrincipal;
// import org.springframework.security.oauth2.jwt.Jwt;
// import org.springframework.web.bind.annotation.DeleteMapping;
// import org.springframework.web.bind.annotation.GetMapping;
// import org.springframework.web.bind.annotation.PatchMapping;
// import org.springframework.web.bind.annotation.PathVariable;
// import org.springframework.web.bind.annotation.PostMapping;
// import org.springframework.web.bind.annotation.RequestBody;
// import org.springframework.web.bind.annotation.RequestMapping;
// import org.springframework.web.bind.annotation.RequestParam;
// import org.springframework.web.bind.annotation.RestController;
// import com.indocampas.indoestate.ai.dto.PageView;
// import com.indocampas.indoestate.ai.service.AiChatService;
// import com.indocampas.indoestate.ai.service.AiSupportService;
// import com.indocampas.indoestate.ai.dto.SupportRequest;
// import com.indocampas.indoestate.ai.dto.TicketView;
// import com.indocampas.indoestate.ai.dto.AdminTicketView;
// import com.indocampas.indoestate.ai.dto.AdminTicketUpdate;
// import jakarta.validation.Valid;

// @RestController
// @RequestMapping("/api/v1")
// public class AiSupportController {

//     private final AiSupportService support;
//     private final AiChatService chat;

//     public AiSupportController(AiSupportService support, AiChatService chat) {
//         this.support = support;
//         this.chat = chat;
//     }

//     @PostMapping("/ai/support")
//     public ResponseEntity<TicketView> create(@AuthenticationPrincipal Jwt jwt,
//             @Valid @RequestBody SupportRequest request) {
//         return ResponseEntity.status(HttpStatus.CREATED).body(support.create(chat.principal(jwt), request));
//     }

//     @GetMapping("/ai/support")
//     public PageView<TicketView> mine(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "0") int page,
//             @RequestParam(defaultValue = "20") int size) {
//         return support.listMine(chat.principal(jwt), page, size);
//     }

//     @GetMapping("/ai/support/{ticketId}")
//     public TicketView one(@AuthenticationPrincipal Jwt jwt, @PathVariable String ticketId) {
//         return support.getMine(chat.principal(jwt), ticketId);
//     }

//     @GetMapping("/admin/ai/support")
//     public PageView<AdminTicketView> adminList(@RequestParam(required = false) String status,
//             @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
//         return support.adminList(status, page, size);
//     }

//     @PatchMapping("/admin/ai/support/{ticketId}")
//     public AdminTicketView adminUpdate(@PathVariable String ticketId, @Valid @RequestBody AdminTicketUpdate update) {
//         return support.adminUpdate(ticketId, update);
//     }

//     @DeleteMapping("/admin/ai/support/{ticketId}")
//     public Map<String, Boolean> adminDelete(@PathVariable String ticketId) {
//         support.adminDelete(ticketId);
//         return Map.of("deleted", true);
//     }
// }


package com.indocampas.indoestate.ai.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.indocampas.indoestate.ai.dto.PageView;
import com.indocampas.indoestate.ai.service.AiChatService;
import com.indocampas.indoestate.ai.service.AiSupportService;
import com.indocampas.indoestate.ai.dto.SupportRequest;
import com.indocampas.indoestate.ai.dto.TicketView;
import com.indocampas.indoestate.ai.dto.AdminTicketView;
import com.indocampas.indoestate.ai.dto.AdminTicketUpdate;
import com.indocampas.indoestate.ai.dto.TicketReplyRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
public class AiSupportController {

    private final AiSupportService support;
    private final AiChatService chat;

    public AiSupportController(AiSupportService support, AiChatService chat) {
        this.support = support;
        this.chat = chat;
    }

    @PostMapping("/ai/support")
    public ResponseEntity<TicketView> create(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody SupportRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(support.create(chat.principal(jwt), request));
    }

    @GetMapping("/ai/support")
    public PageView<TicketView> mine(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return support.listMine(chat.principal(jwt), page, size);
    }

    @GetMapping("/ai/support/{ticketId}")
    public TicketView one(@AuthenticationPrincipal Jwt jwt, @PathVariable String ticketId) {
        return support.getMine(chat.principal(jwt), ticketId);
    }

    /** The user answers the team on one of their own requests. */
    @PostMapping("/ai/support/{ticketId}/replies")
    public ResponseEntity<TicketView> reply(@AuthenticationPrincipal Jwt jwt, @PathVariable String ticketId,
            @Valid @RequestBody TicketReplyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(support.userReply(chat.principal(jwt), ticketId, request.message()));
    }

    @PostMapping("/admin/ai/support/{ticketId}/replies")
    public ResponseEntity<AdminTicketView> adminReply(@PathVariable String ticketId,
            @Valid @RequestBody TicketReplyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(support.adminReply(ticketId, request.message()));
    }

    @GetMapping("/admin/ai/support")
    public PageView<AdminTicketView> adminList(@RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return support.adminList(status, page, size);
    }

    @PatchMapping("/admin/ai/support/{ticketId}")
    public AdminTicketView adminUpdate(@PathVariable String ticketId, @Valid @RequestBody AdminTicketUpdate update) {
        return support.adminUpdate(ticketId, update);
    }

    @DeleteMapping("/admin/ai/support/{ticketId}")
    public Map<String, Boolean> adminDelete(@PathVariable String ticketId) {
        support.adminDelete(ticketId);
        return Map.of("deleted", true);
    }
}
