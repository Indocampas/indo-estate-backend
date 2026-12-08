package com.indocampas.indoestate.ai.service;

import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import com.indocampas.indoestate.ai.config.AiProperties;

@Service
public class AiMessageSanitizer {

    private static final Pattern CONTROL = Pattern.compile("[\\p{Cntrl}&&[^\\n\\t]]");
    private static final Pattern EXTRA_BLANK_LINES = Pattern.compile("\\n{3,}");
    private static final Pattern JWT = Pattern.compile("eyJ[\\w-]{5,}\\.[\\w-]{5,}\\.[\\w-]{5,}");
    private static final Pattern BEARER = Pattern.compile("(?i)bearer\\s+[A-Za-z0-9._~+/=-]{16,}");
    private static final Pattern SECRET_WORD = Pattern
            .compile("(?i)\\b(password|passcode|otp|cvv|pin(?!\\s*code))\\b\\s*(?:is|:|=)?\\s*\\S+");
    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(?:\\.[\\w-]+)+");
    private static final Pattern PHONE = Pattern.compile("(?<!\\d)(?:\\+?91[ -]?)?[6-9]\\d{4}[ -]?\\d{5}(?!\\d)");
    private static final Pattern LONG_NUMBER = Pattern.compile("(?<!\\d)\\d(?:[ -]?\\d){11,18}(?!\\d)");

    private final AiProperties properties;

    public AiMessageSanitizer(AiProperties properties) {
        this.properties = properties;
    }

    public String clean(String text) {
        return clean(text, properties.getMaxMessageChars());
    }

    public String clean(String text, int maxChars) {
        if (text == null)
            return "";
        String t = CONTROL.matcher(text).replaceAll("");
        t = JWT.matcher(t).replaceAll("[token removed]");
        t = BEARER.matcher(t).replaceAll("[token removed]");
        t = SECRET_WORD.matcher(t).replaceAll("$1 [removed]");
        t = EMAIL.matcher(t).replaceAll("[email removed]");
        t = PHONE.matcher(t).replaceAll("[phone removed]");
        t = LONG_NUMBER.matcher(t).replaceAll("[number removed]");
        t = EXTRA_BLANK_LINES.matcher(t).replaceAll("\n\n").strip();
        return truncate(t, maxChars);
    }

    public String reply(String text) {
        if (text == null)
            return "";
        String t = CONTROL.matcher(text).replaceAll("");
        t = JWT.matcher(t).replaceAll("[token removed]");
        t = BEARER.matcher(t).replaceAll("[token removed]");
        t = EXTRA_BLANK_LINES.matcher(t).replaceAll("\n\n").strip();
        return truncate(t, properties.getMaxReplyChars());
    }

    public String title(String text) {
        String firstLine = clean(text).lines().findFirst().orElse("").strip();
        return truncate(firstLine, 60);
    }

    private static String truncate(String text, int max) {
        if (text.length() <= max)
            return text;
        int end = max;
        if (Character.isHighSurrogate(text.charAt(end - 1)))
            end--;
        return text.substring(0, end).stripTrailing();
    }
}
