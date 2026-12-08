package com.indocampas.indoestate.ai.dto;

import jakarta.validation.constraints.Size;

public record AdminTicketUpdate(
        String status,
        @Size(max = 2000) String adminResponse
) {
}
