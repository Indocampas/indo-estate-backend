package com.indocampas.indoestate.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.indocampas.indoestate.ai.config.AiProperties;

class AiMessageSanitizerTest {

    private final AiProperties properties = new AiProperties();
    private final AiMessageSanitizer sanitizer = new AiMessageSanitizer(properties);

    @Test
    void masksLoginTokens() {
        String jwt = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhQGIuY29tIn0.abcdefghijklmnop";
        assertThat(sanitizer.clean("my token " + jwt + " ok")).isEqualTo("my token [token removed] ok");
        assertThat(sanitizer.clean("Authorization: Bearer abcdefghijklmnopqrstuvwxyz123456"))
                .contains("[token removed]").doesNotContain("abcdefghijklmnop");
    }

    @Test
    void masksPasswordsAndOtps() {
        assertThat(sanitizer.clean("my password is Secret@123")).isEqualTo("my password [removed]");
        assertThat(sanitizer.clean("otp: 482913")).isEqualTo("otp [removed]");
        assertThat(sanitizer.clean("OTP 482913 please")).doesNotContain("482913");
    }

    @Test
    void keepsPinCodeBecauseThatIsAnAddress() {
        assertThat(sanitizer.clean("plot near pin code 600001")).isEqualTo("plot near pin code 600001");
    }

    @Test
    void masksLongNumbersPhonesAndEmails() {
        assertThat(sanitizer.clean("card 4111 1111 1111 1111 expires")).contains("[number removed]")
                .doesNotContain("4111");
        assertThat(sanitizer.clean("aadhaar 1234 5678 9012")).contains("[number removed]");
        assertThat(sanitizer.clean("call 9876543210 now")).isEqualTo("call [phone removed] now");
        assertThat(sanitizer.clean("call +91 98765 43210 now")).contains("[phone removed]");
        assertThat(sanitizer.clean("mail me at ravi.k@example.com")).isEqualTo("mail me at [email removed]");
    }

    @Test
    void keepsNormalPropertyQuestionsUntouched() {
        String q = "Show 2.5 acre agricultural land under 80 lakh near Coimbatore, 600001";
        assertThat(sanitizer.clean(q)).isEqualTo(q);
        String ta = "கோயம்புத்தூர் அருகில் 50 லட்சத்துக்குள் நிலம் இருக்கா?";
        assertThat(sanitizer.clean(ta)).isEqualTo(ta);
        String hi = "मुझे 10 लाख के अंदर प्लॉट चाहिए";
        assertThat(sanitizer.clean(hi)).isEqualTo(hi);
    }

    @Test
    void removesControlCharactersAndExtraBlankLines() {
        assertThat(sanitizer.clean("a\u0000b\u0007c")).isEqualTo("abc");
        assertThat(sanitizer.clean("one\n\n\n\n\ntwo")).isEqualTo("one\n\ntwo");
    }

    @Test
    void handlesNullAndLimitsLength() {
        assertThat(sanitizer.clean(null)).isEmpty();
        properties.setMaxMessageChars(100);
        assertThat(sanitizer.clean("x".repeat(500))).hasSize(100);
    }

    @Test
    void titleIsFirstLineAndShort() {
        assertThat(sanitizer.title("How do I add my property?\nSecond line")).isEqualTo("How do I add my property?");
        assertThat(sanitizer.title("y".repeat(200))).hasSize(60);
        assertThat(sanitizer.title("   ")).isEmpty();
    }
}
