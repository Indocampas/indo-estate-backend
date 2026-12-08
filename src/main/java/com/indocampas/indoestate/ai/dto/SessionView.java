package com.indocampas.indoestate.ai.dto;

import java.time.Instant;

import com.indocampas.indoestate.ai.model.AiChatSession;

public record SessionView(
        String id,
        String title,
        String activeMode,
        String preferredLanguage,
        String status,
        int messageCount,
        Instant createdAt,
        Instant updatedAt) {

    public static SessionView of(AiChatSession s) {
        return new SessionView(s.getId(), s.getTitle(), s.getActiveMode(), s.getPreferredLanguage(),
                s.getStatus(), s.getMessageCount(), s.getCreatedAt(), s.getUpdatedAt());
    }
}
