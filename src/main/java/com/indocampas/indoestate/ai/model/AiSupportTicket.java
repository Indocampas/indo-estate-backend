// package com.indocampas.indoestate.ai.model;

// import java.time.Instant;

// import org.springframework.data.annotation.Id;
// import org.springframework.data.mongodb.core.mapping.Document;

// import lombok.Getter;
// import lombok.NoArgsConstructor;
// import lombok.Setter;

// @Document(collection = "ai_support_tickets")
// @Getter
// @Setter
// @NoArgsConstructor
// public class AiSupportTicket {

//     public static final String OPEN = "OPEN";
//     public static final String IN_PROGRESS = "IN_PROGRESS";
//     public static final String RESOLVED = "RESOLVED";
//     public static final String CLOSED = "CLOSED";

//     @Id
//     private String id;

//     private String userId;
//     private String userEmail;
//     private String userName;
//     private String userMode;

//     private String sessionId;

//     private String subject;
//     private String description;
//     private String conversationExcerpt;

//     private String language;
//     private String status;
//     private String adminResponse;

//     private Instant createdAt;
//     private Instant updatedAt;
// }


package com.indocampas.indoestate.ai.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import com.indocampas.indoestate.contact.dto.ThreadReply;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Document(collection = "ai_support_tickets")
@Getter
@Setter
@NoArgsConstructor
public class AiSupportTicket {

    public static final String OPEN = "OPEN";
    public static final String IN_PROGRESS = "IN_PROGRESS";
    public static final String RESOLVED = "RESOLVED";
    public static final String CLOSED = "CLOSED";

    @Id
    private String id;

    private String userId;
    private String userEmail;
    private String userName;
    private String userMode;

    private String sessionId;

    private String subject;
    private String description;
    private String conversationExcerpt;

    private String language;
    private String status;
    private String adminResponse;

    private List<ThreadReply> replies = new ArrayList<>();

    private Instant createdAt;
    private Instant updatedAt;

    public List<ThreadReply> getReplies() {
        if (replies == null) {
            replies = new ArrayList<>();
        }
        return replies;
    }
}
