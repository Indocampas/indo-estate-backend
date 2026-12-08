package com.indocampas.indoestate.ai.dto;

import jakarta.validation.constraints.Size;

public record CreateSessionRequest(
        @Size(max = 80, message = "Title is too long") String title,
        @Size(max = 8, message = "Invalid language") String preferredLanguage) {
}
