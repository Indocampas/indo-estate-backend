// package com.indocampas.indoestate.ai.model;

// import java.time.Instant;

// import org.springframework.data.annotation.Id;
// import org.springframework.data.mongodb.core.index.CompoundIndex;
// import org.springframework.data.mongodb.core.mapping.Document;

// import lombok.Getter;
// import lombok.NoArgsConstructor;
// import lombok.Setter;

// @Document(collection = "ai_chat_messages")
// @CompoundIndex(name = "ai_message_session_created", def = "{'sessionId': 1, 'createdAt': -1}")
// @Getter
// @Setter
// @NoArgsConstructor
// public class AiChatMessage {

//     public static final String SENDER_USER = "USER";
//     public static final String SENDER_ASSISTANT = "ASSISTANT";

//     public static final String TYPE_TEXT = "TEXT";

//     @Id
//     private String id;
//     private String sessionId;
//     private String userId;
//     private String sender;
//     private String message;
//     private String language;
//     private String messageType;
//     private Instant createdAt;
// }

package com.indocampas.indoestate.ai.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Document(collection = "ai_chat_messages")
@CompoundIndex(name = "ai_message_session_created", def = "{'sessionId': 1, 'createdAt': -1}")
@Getter
@Setter
@NoArgsConstructor
public class AiChatMessage {

    public static final String SENDER_USER = "USER";
    public static final String SENDER_ASSISTANT = "ASSISTANT";

    public static final String TYPE_TEXT = "TEXT";

    @Id
    private String id;
    private String sessionId;
    private String userId;
    private String sender;
    private String message;
    private String language;
    private String messageType;
    private Instant createdAt;
    private String richJson;
}

