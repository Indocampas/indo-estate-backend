package com.indocampas.indoestate.notifications;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Document(collection = "notifications")
@Getter
@Setter
@NoArgsConstructor
public class Notification {
    @Id
    private String id;
    @Indexed
    private String userEmail;
    @Indexed
    private boolean admin;
    private String type;
    private String title;
    private String body;
    private boolean read;
    private String relatedId;
    private Instant createdAt;
}
