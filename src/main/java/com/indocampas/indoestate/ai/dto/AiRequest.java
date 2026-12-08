package com.indocampas.indoestate.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiRequest(
        @NotBlank @Size(max = 1000) String message,
        String sessionId,
        @Size(max = 8) String preferredLanguage) {
}
