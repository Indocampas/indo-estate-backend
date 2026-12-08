package com.indocampas.indoestate.app_settings.dto;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Document(collection = "app_settings")
@Getter
@Setter
@NoArgsConstructor
public class AppSettings {
    @Id
    private String id = "global";
    private String organization = "Indo Campas Real Estate";
    private String supportEmail = "";
    private String supportPhone = "";
    private String address = "";
    private String workingHours = "Mon - Sat, 9:30 AM - 6:30 PM";
    private Instant updatedAt;
}
