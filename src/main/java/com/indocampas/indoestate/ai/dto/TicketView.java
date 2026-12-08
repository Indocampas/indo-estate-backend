// package com.indocampas.indoestate.ai.dto;

// import java.time.Instant;

// import com.indocampas.indoestate.ai.model.AiSupportTicket;

// public record TicketView(
//         String id,
//         String subject,
//         String description,
//         String status,
//         String adminResponse,
//         Instant createdAt,
//         Instant updatedAt
// ) {
//     public static TicketView of(AiSupportTicket ticket) {
//         return new TicketView(
//                 ticket.getId(),
//                 ticket.getSubject(),
//                 ticket.getDescription(),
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

public record TicketView(
        String id,
        String subject,
        String description,
        String status,
        String adminResponse,
        List<ThreadReply> replies,
        Instant createdAt,
        Instant updatedAt
) {
    public static TicketView of(AiSupportTicket ticket) {
        return new TicketView(
                ticket.getId(),
                ticket.getSubject(),
                ticket.getDescription(),
                ticket.getStatus(),
                ticket.getAdminResponse(),
                ticket.getReplies(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }
}
