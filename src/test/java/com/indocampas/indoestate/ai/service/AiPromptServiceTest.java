package com.indocampas.indoestate.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AiPromptServiceTest {

    private final AiPromptService prompts = new AiPromptService();

    @Test
    void buyerPromptHasBuyerGuidanceOnly() {
        String p = prompts.systemPrompt(new AiPrincipal("u", "a@b.com", "BUYER", "A"), "ta", "Tamil");
        assertThat(p).contains("CURRENT MODE: BUYER").doesNotContain("CURRENT MODE: SELLER").contains("Tamil");
    }

    @Test
    void sellerPromptHasSellerGuidanceOnly() {
        String p = prompts.systemPrompt(new AiPrincipal("u", "a@b.com", "SELLER", "A"), "en", "English");
        assertThat(p).contains("CURRENT MODE: SELLER").doesNotContain("CURRENT MODE: BUYER");
    }

    @Test
    void safetyRulesAreAlwaysPresent() {
        String p = prompts.systemPrompt(new AiPrincipal("u", "a@b.com", "BUYER", "A"), "en", "English");
        assertThat(p).contains("NOT an official valuation").contains("NOT a legal title check")
                .contains("cannot approve").contains("Never share any seller");
    }
}
