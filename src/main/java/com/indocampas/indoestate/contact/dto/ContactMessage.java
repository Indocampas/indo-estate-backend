// package com.indocampas.indoestate.contact.dto;

// import java.time.Instant;

// import org.springframework.data.annotation.Id;
// import org.springframework.data.mongodb.core.index.Indexed;
// import org.springframework.data.mongodb.core.mapping.Document;

// import lombok.Getter;
// import lombok.NoArgsConstructor;
// import lombok.Setter;

// @Document(collection = "contact_messages")
// @Getter
// @Setter
// @NoArgsConstructor
// public class ContactMessage {
//     @Id
//     private String id;
//     @Indexed
//     private String userEmail;
//     private String userName;
//     private String userMobile;
//     private String userRole;
//     private String subject;
//     private String message;
//     private boolean guest;
//     @Indexed
//     private String status;
//     private String adminNote;
//     private Instant createdAt;
//     private Instant updatedAt;

//     public void setGuest(boolean b) {
//         // TODO Auto-generated method stub
//         throw new UnsupportedOperationException("Unimplemented method 'setGuest'");
//     }
// }


package com.indocampas.indoestate.contact.dto;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Document(collection = "contact_messages")
@Getter
@Setter
@NoArgsConstructor
public class ContactMessage {
    @Id
    private String id;
    @Indexed
    private String userEmail;
    private String userName;
    private String userMobile;
    private String userRole;
    private String subject;
    private String message;
    @Indexed
    private String status;
    /** Internal note. Only admins see it; it is never sent to the user. */
    private String adminNote;
    /** The back-and-forth after the first message, oldest first. */
    private List<ThreadReply> replies = new ArrayList<>();
    private Instant createdAt;
    private Instant updatedAt;

    public List<ThreadReply> getReplies() {
        if (replies == null) {
            replies = new ArrayList<>();
        }
        return replies;
    }

    public void setGuest(boolean b) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'setGuest'");
    }
}
