package com.indocampas.indoestate.ai.service;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.indocampas.indoestate.ai.config.AiProperties;

@Service
public class AiLanguageService {

    private static final Map<Character.UnicodeScript, List<String>> SCRIPT_LANGUAGES = new EnumMap<>(
            Character.UnicodeScript.class);

    static {
        SCRIPT_LANGUAGES.put(Character.UnicodeScript.TAMIL, List.of("ta"));
        SCRIPT_LANGUAGES.put(Character.UnicodeScript.TELUGU, List.of("te"));
        SCRIPT_LANGUAGES.put(Character.UnicodeScript.MALAYALAM, List.of("ml"));
        SCRIPT_LANGUAGES.put(Character.UnicodeScript.KANNADA, List.of("kn"));
        SCRIPT_LANGUAGES.put(Character.UnicodeScript.BENGALI, List.of("bn"));
        SCRIPT_LANGUAGES.put(Character.UnicodeScript.GUJARATI, List.of("gu"));
        SCRIPT_LANGUAGES.put(Character.UnicodeScript.GURMUKHI, List.of("pa"));
        SCRIPT_LANGUAGES.put(Character.UnicodeScript.ORIYA, List.of("or"));
        SCRIPT_LANGUAGES.put(Character.UnicodeScript.ARABIC, List.of("ur"));
        SCRIPT_LANGUAGES.put(Character.UnicodeScript.DEVANAGARI, List.of("hi", "mr"));
    }

    private final AiProperties properties;

    public AiLanguageService(AiProperties properties) {
        this.properties = properties;
    }

    private static boolean isScriptCharacter(int cp) {
        if (Character.isLetter(cp))
            return true;
        int type = Character.getType(cp);
        return type == Character.NON_SPACING_MARK || type == Character.COMBINING_SPACING_MARK;
    }

    public List<AiProperties.Language> supported() {
        return properties.getLanguages();
    }

    public boolean isSupported(String code) {
        if (code == null)
            return false;
        return properties.getLanguages().stream().anyMatch(l -> code.equals(l.getCode()));
    }

    public String normalize(String code) {
        if (code != null) {
            String c = code.trim().toLowerCase(Locale.ROOT).replace('_', '-');
            int dash = c.indexOf('-');
            if (dash > 0)
                c = c.substring(0, dash);
            if (isSupported(c))
                return c;
        }
        return properties.getDefaultLanguage();
    }

    public String detectReplyLanguage(String text, String preferred) {
        String chosen = normalize(preferred);
        if (text == null || text.isBlank())
            return chosen;

        Map<Character.UnicodeScript, Integer> counts = new EnumMap<>(Character.UnicodeScript.class);
        text.codePoints().filter(AiLanguageService::isScriptCharacter).forEach(cp -> {
            Character.UnicodeScript script = Character.UnicodeScript.of(cp);
            if (script != Character.UnicodeScript.COMMON && script != Character.UnicodeScript.INHERITED) {
                counts.merge(script, 1, Integer::sum);
            }
        });

        Character.UnicodeScript best = null;
        int bestCount = 0;
        for (Map.Entry<Character.UnicodeScript, Integer> e : counts.entrySet()) {
            boolean latin = e.getKey() == Character.UnicodeScript.LATIN;
            boolean bestIsLatin = best == Character.UnicodeScript.LATIN;
            if (e.getValue() > bestCount || (e.getValue() == bestCount && bestIsLatin && !latin)) {
                best = e.getKey();
                bestCount = e.getValue();
            }
        }
        if (best == null || best == Character.UnicodeScript.LATIN)
            return chosen;

        List<String> candidates = SCRIPT_LANGUAGES.get(best);
        if (candidates == null)
            return chosen;
        if (candidates.contains(chosen))
            return chosen;
        for (String candidate : candidates) {
            if (isSupported(candidate))
                return candidate;
        }
        return chosen;
    }
}
