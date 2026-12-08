package com.indocampas.indoestate.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupportRequest(
        @NotBlank @Size(max = 150) String subject,
        @NotBlank @Size(max = 2000) String description,
        String sessionId,
        Boolean shareConversation
) {
}
