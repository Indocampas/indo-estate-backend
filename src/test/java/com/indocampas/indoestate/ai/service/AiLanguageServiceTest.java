package com.indocampas.indoestate.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.indocampas.indoestate.ai.config.AiProperties;

class AiLanguageServiceTest {

    private final AiProperties properties = new AiProperties();
    private final AiLanguageService service = new AiLanguageService(properties);

    @Test
    void defaultListHasTheTwelveLanguages() {
        assertThat(service.supported()).extracting(AiProperties.Language::getCode)
                .containsExactly("en", "ta", "hi", "te", "ml", "kn", "bn", "mr", "gu", "pa", "or", "ur");
    }

    @Test
    void normalizeHandlesCaseRegionAndUnknownValues() {
        assertThat(service.normalize("TA")).isEqualTo("ta");
        assertThat(service.normalize("ta-IN")).isEqualTo("ta");
        assertThat(service.normalize("hi_IN")).isEqualTo("hi");
        assertThat(service.normalize("xx")).isEqualTo("en");
        assertThat(service.normalize("")).isEqualTo("en");
        assertThat(service.normalize(null)).isEqualTo("en");
    }

    @Test
    void detectsEachScript() {
        assertThat(service.detectReplyLanguage("இந்த நிலம் எவ்வளவு?", "en")).isEqualTo("ta");
        assertThat(service.detectReplyLanguage("ఈ భూమి ధర ఎంత?", "en")).isEqualTo("te");
        assertThat(service.detectReplyLanguage("ഈ സ്ഥലത്തിന്റെ വില?", "en")).isEqualTo("ml");
        assertThat(service.detectReplyLanguage("ಈ ಜಮೀನಿನ ಬೆಲೆ ಏನು?", "en")).isEqualTo("kn");
        assertThat(service.detectReplyLanguage("এই জমির দাম কত?", "en")).isEqualTo("bn");
        assertThat(service.detectReplyLanguage("આ જમીનની કિંમત શું છે?", "en")).isEqualTo("gu");
        assertThat(service.detectReplyLanguage("ਇਸ ਜ਼ਮੀਨ ਦੀ ਕੀਮਤ ਕੀ ਹੈ?", "en")).isEqualTo("pa");
        assertThat(service.detectReplyLanguage("ଏହି ଜମିର ମୂଲ୍ୟ କେତେ?", "en")).isEqualTo("or");
        assertThat(service.detectReplyLanguage("اس زمین کی قیمت کیا ہے؟", "en")).isEqualTo("ur");
    }

    @Test
    void devanagariFollowsTheChosenLanguage() {
        String text = "या जमिनीची किंमत काय आहे?";
        assertThat(service.detectReplyLanguage(text, "mr")).isEqualTo("mr");
        assertThat(service.detectReplyLanguage(text, "hi")).isEqualTo("hi");
        assertThat(service.detectReplyLanguage(text, "en")).isEqualTo("hi");
    }

    @Test
    void romanTextKeepsTheChosenLanguageSoTanglishWorks() {
        assertThat(service.detectReplyLanguage("intha land evlo price", "ta")).isEqualTo("ta");
        assertThat(service.detectReplyLanguage("yeh plot kitne ka hai", "hi")).isEqualTo("hi");
        assertThat(service.detectReplyLanguage("How much is this plot?", "en")).isEqualTo("en");
        assertThat(service.detectReplyLanguage("12345 ???", "ta")).isEqualTo("ta");
        assertThat(service.detectReplyLanguage(null, "te")).isEqualTo("te");
    }

    @Test
    void mixedTextUsesTheMainScript() {
        assertThat(service.detectReplyLanguage("இந்த plot எவ்வளவு price?", "en")).isEqualTo("ta");
        assertThat(service.detectReplyLanguage("What is the price of நிலம்?", "en")).isEqualTo("en");
    }

    @Test
    void usesTheConfiguredListNotAHardcodedOne() {
        properties.setLanguages(List.of(new AiProperties.Language("en", "English", "English"),
                new AiProperties.Language("ta", "Tamil", "தமிழ்")));
        assertThat(service.isSupported("hi")).isFalse();
        assertThat(service.normalize("hi")).isEqualTo("en");
        assertThat(service.detectReplyLanguage("இந்த நிலம்", "en")).isEqualTo("ta");
        assertThat(service.detectReplyLanguage("यह प्लॉट", "ta")).isEqualTo("ta");
    }
}
