package com.indocampas.indoestate.push;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Document(collection = "device_tokens")
@Getter
@Setter
@NoArgsConstructor
public class DeviceToken {
    @Id
    private String id;
    @Indexed(unique = true)
    private String token;
    @Indexed
    private String userEmail;
    @Indexed
    private String role;
    private String platform;
    private Instant updatedAt;
}
