// package com.indocampas.indoestate.ai.dto;

// import java.time.Instant;

// import com.indocampas.indoestate.ai.model.AiSupportTicket;

// public record AdminTicketView(
//         String id,
//         String userId,
//         String userEmail,
//         String userName,
//         String userMode,
//         String sessionId,
//         String subject,
//         String description,
//         String conversationExcerpt,
//         String language,
//         String status,
//         String adminResponse,
//         Instant createdAt,
//         Instant updatedAt
// ) {
//     public static AdminTicketView of(AiSupportTicket ticket) {
//         return new AdminTicketView(
//                 ticket.getId(),
//                 ticket.getUserId(),
//                 ticket.getUserEmail(),
//                 ticket.getUserName(),
//                 ticket.getUserMode(),
//                 ticket.getSessionId(),
//                 ticket.getSubject(),
//                 ticket.getDescription(),
//                 ticket.getConversationExcerpt(),
//                 ticket.getLanguage(),
//                 ticket.getStatus(),
//                 ticket.getAdminResponse(),
//                 ticket.getCreatedAt(),
//                 ticket.getUpdatedAt()
//         );
//     }
// }


package com.indocampas.indoestate.ai.dto;

import java.time.Instant;
import java.util.List;

import com.indocampas.indoestate.ai.model.AiSupportTicket;
import com.indocampas.indoestate.contact.dto.ThreadReply;

public record AdminTicketView(
        String id,
        String userId,
        String userEmail,
        String userName,
        String userMode,
        String sessionId,
        String subject,
        String description,
        String conversationExcerpt,
        String language,
        String status,
        String adminResponse,
        List<ThreadReply> replies,
        Instant createdAt,
        Instant updatedAt
) {
    public static AdminTicketView of(AiSupportTicket ticket) {
        return new AdminTicketView(
                ticket.getId(),
                ticket.getUserId(),
                ticket.getUserEmail(),
                ticket.getUserName(),
                ticket.getUserMode(),
                ticket.getSessionId(),
                ticket.getSubject(),
                ticket.getDescription(),
                ticket.getConversationExcerpt(),
                ticket.getLanguage(),
                ticket.getStatus(),
                ticket.getAdminResponse(),
                ticket.getReplies(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }
}
