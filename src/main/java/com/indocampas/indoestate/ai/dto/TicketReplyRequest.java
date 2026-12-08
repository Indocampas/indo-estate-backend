package com.indocampas.indoestate.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TicketReplyRequest(@NotBlank @Size(max = 2000) String message) {
}
