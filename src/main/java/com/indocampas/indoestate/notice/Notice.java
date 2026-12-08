package com.indocampas.indoestate.notice;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Document(collection = "notices")
@Getter
@Setter
@NoArgsConstructor
public class Notice {
    @Id
    private String id;
    private String title;
    private String message;
    /** All, Buyer or Seller */
    private String audience = "All";
    @Indexed
    private boolean published;
    private String attachmentUrl;
    private String attachmentName;
    private Instant createdAt;
    private Instant updatedAt;
}
