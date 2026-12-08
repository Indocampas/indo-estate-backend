// package com.indocampas.indoestate.ai.dto;

// import java.util.List;

// public record AiResponse(
//         String sessionId,
//         String title,
//         MessageView message,
//         String language,
//         boolean needsAdminSupport,
//         String supportReason,
//         List<ActionView> actions) {
// }
package com.indocampas.indoestate.ai.dto;

import java.util.List;

public record AiResponse(
        String sessionId,
        String title,
        MessageView message,
        String language,
        boolean needsAdminSupport,
        String supportReason,
        List<ActionView> actions,
        List<PropertyCardView> properties) {

    public AiResponse(String sessionId, String title, MessageView message, String language,
            boolean needsAdminSupport, String supportReason, List<ActionView> actions) {
        this(sessionId, title, message, language, needsAdminSupport, supportReason, actions, List.of());
    }
}
