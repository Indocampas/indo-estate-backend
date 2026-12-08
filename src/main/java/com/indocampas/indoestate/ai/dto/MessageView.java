// package com.indocampas.indoestate.ai.dto;

// import java.time.Instant;

// import com.indocampas.indoestate.ai.model.AiChatMessage;

// public record MessageView(
//         String id,
//         String sessionId,
//         String sender,
//         String message,
//         String language,
//         String messageType,
//         Instant createdAt) {

//     public static MessageView of(AiChatMessage m) {
//         return new MessageView(m.getId(), m.getSessionId(), m.getSender(), m.getMessage(),
//                 m.getLanguage(), m.getMessageType(), m.getCreatedAt());
//     }
// }
package com.indocampas.indoestate.ai.dto;

import java.time.Instant;
import java.util.List;

import com.indocampas.indoestate.ai.model.AiChatMessage;

public record MessageView(
        String id,
        String sessionId,
        String sender,
        String message,
        String language,
        String messageType,
        Instant createdAt,
        List<PropertyCardView> properties,
        List<ActionView> actions) {

    public MessageView(String id, String sessionId, String sender, String message, String language,
            String messageType, Instant createdAt) {
        this(id, sessionId, sender, message, language, messageType, createdAt, List.of(), List.of());
    }

    public static MessageView of(AiChatMessage m) {
        return new MessageView(m.getId(), m.getSessionId(), m.getSender(), m.getMessage(),
                m.getLanguage(), m.getMessageType(), m.getCreatedAt(),
                AiRichContent.properties(m.getRichJson()), AiRichContent.actions(m.getRichJson()));
    }
}
