package com.indocampas.indoestate.ai.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Document(collection = "ai_chat_sessions")
@CompoundIndex(name = "ai_session_user_updated", def = "{'userId': 1, 'updatedAt': -1}")
@Getter
@Setter
@NoArgsConstructor
public class AiChatSession {

    public static final String ACTIVE = "ACTIVE";

    @Id
    private String id;
    private String userId;
    private String title;
    private String activeMode;
    private String preferredLanguage;
    private String status;
    private int messageCount;
    private Instant createdAt;
    private Instant updatedAt;
}
