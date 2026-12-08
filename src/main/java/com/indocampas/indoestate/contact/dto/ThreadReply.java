package com.indocampas.indoestate.contact.dto;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ThreadReply {

    public static final String USER = "USER";
    public static final String ADMIN = "ADMIN";

    /** USER or ADMIN. */
    private String sender;
    private String text;
    private Instant createdAt;

    public static ThreadReply of(String sender, String text) {
        return new ThreadReply(sender, text, Instant.now());
    }
}
