package com.indocampas.indoestate.ai.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.indocampas.indoestate.ai.dto.AiRequest;
import com.indocampas.indoestate.ai.dto.AiResponse;
import com.indocampas.indoestate.ai.config.AiProperties;

import com.indocampas.indoestate.ai.dto.CreateSessionRequest;
import com.indocampas.indoestate.ai.dto.MessageView;
import com.indocampas.indoestate.ai.dto.PageView;
import com.indocampas.indoestate.ai.dto.SessionView;
import com.indocampas.indoestate.ai.service.AiChatService;
import com.indocampas.indoestate.ai.service.AiLanguageService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/ai")
public class AiChatController {

    private final AiChatService chat;
    private final AiLanguageService languages;

    public AiChatController(AiChatService chat, AiLanguageService languages) {
        this.chat = chat;
        this.languages = languages;
    }

    @GetMapping("/languages")
    public List<AiProperties.Language> languages(@AuthenticationPrincipal Jwt jwt) {
        chat.principal(jwt);
        return languages.supported();
    }

    @PostMapping("/chat")
    public AiResponse chat(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AiRequest request) {
        return chat.chat(chat.principal(jwt), request);
    }

    @PostMapping("/sessions")
    public ResponseEntity<SessionView> createSession(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody(required = false) CreateSessionRequest body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(chat.createSession(chat.principal(jwt), body));
    }

    @GetMapping("/sessions")
    public PageView<SessionView> sessions(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return chat.listSessions(chat.principal(jwt), page, size);
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public PageView<MessageView> messages(@AuthenticationPrincipal Jwt jwt, @PathVariable String sessionId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        return chat.listMessages(chat.principal(jwt), sessionId, page, size);
    }

    @DeleteMapping("/sessions/{sessionId}")
    public Map<String, Boolean> deleteSession(@AuthenticationPrincipal Jwt jwt, @PathVariable String sessionId) {
        chat.deleteSession(chat.principal(jwt), sessionId);
        return Map.of("deleted", true);
    }
}
