// package com.indocampas.indoestate.ai.config;

// import java.util.ArrayList;
// import java.util.List;

// import org.springframework.boot.context.properties.ConfigurationProperties;

// @ConfigurationProperties(prefix = "ai")
// public class AiProperties {

//     private int retentionDays = 180;
//     private int maxMessageChars = 1000;
//     private int maxSessionsPerUser = 200;
//     private int maxPageSize = 100;
//     private String defaultLanguage = "en";
//     private List<Language> languages = defaultLanguages();

//     private String provider = "openai";
//     private String baseUrl = "https://api.openai.com/v1";
//     private String apiKey = "";
//     private String model = "gpt-4o-mini";
//     private String maxTokensParam = "max_completion_tokens";
//     private int connectTimeoutMs = 5000;
//     private int readTimeoutMs = 45000;
//     private int maxOutputTokens = 800;

//     private int maxContextMessages = 12;
//     private int maxToolRounds = 3;
//     private int maxToolResults = 6;
//     private int maxReplyChars = 4000;

//     private int rateLimitPerMinute = 10;
//     private int rateLimitPerDay = 150;
//     private int maxOpenTickets = 5;

//     public boolean isConfigured() {
//         return apiKey != null && !apiKey.isBlank();
//     }

//     public int getRetentionDays() {
//         return retentionDays;
//     }

//     public void setRetentionDays(int retentionDays) {
//         this.retentionDays = Math.max(1, retentionDays);
//     }

//     public int getMaxMessageChars() {
//         return maxMessageChars;
//     }

//     public void setMaxMessageChars(int maxMessageChars) {
//         this.maxMessageChars = Math.max(50, maxMessageChars);
//     }

//     public int getMaxSessionsPerUser() {
//         return maxSessionsPerUser;
//     }

//     public void setMaxSessionsPerUser(int maxSessionsPerUser) {
//         this.maxSessionsPerUser = Math.max(1, maxSessionsPerUser);
//     }

//     public int getMaxPageSize() {
//         return maxPageSize;
//     }

//     public void setMaxPageSize(int maxPageSize) {
//         this.maxPageSize = Math.max(1, maxPageSize);
//     }

//     public String getDefaultLanguage() {
//         return defaultLanguage;
//     }

//     public void setDefaultLanguage(String defaultLanguage) {
//         this.defaultLanguage = defaultLanguage;
//     }

//     public List<Language> getLanguages() {
//         return languages;
//     }

//     public void setLanguages(List<Language> languages) {
//         this.languages = languages;
//     }

//     public String getProvider() {
//         return provider;
//     }

//     public void setProvider(String provider) {
//         this.provider = provider;
//     }

//     public String getBaseUrl() {
//         return baseUrl == null ? "" : baseUrl.replaceAll("/+$", "");
//     }

//     public void setBaseUrl(String baseUrl) {
//         this.baseUrl = baseUrl;
//     }

//     public String getApiKey() {
//         return apiKey;
//     }

//     public void setApiKey(String apiKey) {
//         this.apiKey = apiKey == null ? "" : apiKey.trim();
//     }

//     public String getModel() {
//         return model;
//     }

//     public void setModel(String model) {
//         this.model = model;
//     }

//     public String getMaxTokensParam() {
//         return maxTokensParam;
//     }

//     public void setMaxTokensParam(String maxTokensParam) {
//         this.maxTokensParam = maxTokensParam;
//     }

//     public int getConnectTimeoutMs() {
//         return connectTimeoutMs;
//     }

//     public void setConnectTimeoutMs(int connectTimeoutMs) {
//         this.connectTimeoutMs = Math.max(500, connectTimeoutMs);
//     }

//     public int getReadTimeoutMs() {
//         return readTimeoutMs;
//     }

//     public void setReadTimeoutMs(int readTimeoutMs) {
//         this.readTimeoutMs = Math.max(1000, readTimeoutMs);
//     }

//     public int getMaxOutputTokens() {
//         return maxOutputTokens;
//     }

//     public void setMaxOutputTokens(int maxOutputTokens) {
//         this.maxOutputTokens = Math.max(100, maxOutputTokens);
//     }

//     public int getMaxContextMessages() {
//         return maxContextMessages;
//     }

//     public void setMaxContextMessages(int maxContextMessages) {
//         this.maxContextMessages = Math.max(2, maxContextMessages);
//     }

//     public int getMaxToolRounds() {
//         return maxToolRounds;
//     }

//     public void setMaxToolRounds(int maxToolRounds) {
//         this.maxToolRounds = Math.max(0, Math.min(maxToolRounds, 5));
//     }

//     public int getMaxToolResults() {
//         return maxToolResults;
//     }

//     public void setMaxToolResults(int maxToolResults) {
//         this.maxToolResults = Math.max(1, Math.min(maxToolResults, 15));
//     }

//     public int getMaxReplyChars() {
//         return maxReplyChars;
//     }

//     public void setMaxReplyChars(int maxReplyChars) {
//         this.maxReplyChars = Math.max(200, maxReplyChars);
//     }

//     public int getRateLimitPerMinute() {
//         return rateLimitPerMinute;
//     }

//     public void setRateLimitPerMinute(int rateLimitPerMinute) {
//         this.rateLimitPerMinute = Math.max(1, rateLimitPerMinute);
//     }

//     public int getRateLimitPerDay() {
//         return rateLimitPerDay;
//     }

//     public void setRateLimitPerDay(int rateLimitPerDay) {
//         this.rateLimitPerDay = Math.max(1, rateLimitPerDay);
//     }

//     public int getMaxOpenTickets() {
//         return maxOpenTickets;
//     }

//     public void setMaxOpenTickets(int maxOpenTickets) {
//         this.maxOpenTickets = Math.max(1, maxOpenTickets);
//     }

//     public static class Language {
//         private String code;
//         private String name;
//         private String nativeName;

//         public Language() {
//         }

//         public Language(String code, String name, String nativeName) {
//             this.code = code;
//             this.name = name;
//             this.nativeName = nativeName;
//         }

//         public String getCode() {
//             return code;
//         }

//         public void setCode(String code) {
//             this.code = code;
//         }

//         public String getName() {
//             return name;
//         }

//         public void setName(String name) {
//             this.name = name;
//         }

//         public String getNativeName() {
//             return nativeName;
//         }

//         public void setNativeName(String nativeName) {
//             this.nativeName = nativeName;
//         }
//     }

//     static List<Language> defaultLanguages() {
//         List<Language> list = new ArrayList<>();
//         list.add(new Language("en", "English", "English"));
//         list.add(new Language("ta", "Tamil", "\u0BA4\u0BAE\u0BBF\u0BB4\u0BCD"));
//         list.add(new Language("hi", "Hindi", "\u0939\u093F\u0928\u094D\u0926\u0940"));
//         list.add(new Language("te", "Telugu", "\u0C24\u0C46\u0C32\u0C41\u0C17\u0C41"));
//         list.add(new Language("ml", "Malayalam", "\u0D2E\u0D32\u0D2F\u0D3E\u0D33\u0D02"));
//         list.add(new Language("kn", "Kannada", "\u0C95\u0CA8\u0CCD\u0CA8\u0CA1"));
//         list.add(new Language("bn", "Bengali", "\u09AC\u09BE\u0982\u09B2\u09BE"));
//         list.add(new Language("mr", "Marathi", "\u092E\u0930\u093E\u0920\u0940"));
//         list.add(new Language("gu", "Gujarati", "\u0A97\u0AC1\u0A9C\u0AB0\u0ABE\u0AA4\u0AC0"));
//         list.add(new Language("pa", "Punjabi", "\u0A2A\u0A70\u0A1C\u0A3E\u0A2C\u0A40"));
//         list.add(new Language("or", "Odia", "\u0B13\u0B21\u0B3C\u0B3F\u0B06"));
//         list.add(new Language("ur", "Urdu", "\u0627\u0631\u062F\u0648"));
//         return list;
//     }
// }
package com.indocampas.indoestate.ai.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    private int retentionDays = 180;
    private int maxMessageChars = 1000;
    private int maxSessionsPerUser = 200;
    private int maxPageSize = 100;
    private String defaultLanguage = "en";
    private List<Language> languages = defaultLanguages();

    private String provider = "openai";
    private String baseUrl = "https://openrouter.ai/api/v1";
    private String apiKey = "";
    private String model = "openai/gpt-4o-mini";
    private String maxTokensParam = "max_tokens";
    private int connectTimeoutMs = 5000;
    private int readTimeoutMs = 45000;
    private int maxOutputTokens = 800;

    private int maxContextMessages = 12;
    private int maxToolRounds = 3;
    private int maxToolResults = 6;
    private int maxReplyChars = 4000;

    private int rateLimitPerMinute = 10;
    private int rateLimitPerDay = 150;
    private int maxOpenTickets = 5;

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    public int getRetentionDays() {
        return retentionDays;
    }

    public void setRetentionDays(int retentionDays) {
        this.retentionDays = Math.max(1, retentionDays);
    }

    public int getMaxMessageChars() {
        return maxMessageChars;
    }

    public void setMaxMessageChars(int maxMessageChars) {
        this.maxMessageChars = Math.max(50, maxMessageChars);
    }

    public int getMaxSessionsPerUser() {
        return maxSessionsPerUser;
    }

    public void setMaxSessionsPerUser(int maxSessionsPerUser) {
        this.maxSessionsPerUser = Math.max(1, maxSessionsPerUser);
    }

    public int getMaxPageSize() {
        return maxPageSize;
    }

    public void setMaxPageSize(int maxPageSize) {
        this.maxPageSize = Math.max(1, maxPageSize);
    }

    public String getDefaultLanguage() {
        return defaultLanguage;
    }

    public void setDefaultLanguage(String defaultLanguage) {
        this.defaultLanguage = defaultLanguage;
    }

    public List<Language> getLanguages() {
        return languages;
    }

    public void setLanguages(List<Language> languages) {
        this.languages = languages;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    /** True when the key is an OpenRouter key (starts with "sk-or-"). */
    public boolean isOpenRouterKey() {
        return apiKey != null && apiKey.startsWith("sk-or-");
    }

    public String getBaseUrl() {
        String url = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        // An OpenRouter key only works against OpenRouter. If the URL still points to
        // OpenAI (or is empty), switch it automatically instead of failing with 401.
        if (isOpenRouterKey() && (url.isEmpty() || url.contains("api.openai.com"))) {
            return "https://openrouter.ai/api/v1";
        }
        return url;
    }

    public boolean isOpenRouter() {
        return getBaseUrl().contains("openrouter.ai");
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    public String getModel() {
        String m = model == null ? "" : model.trim();
        // OpenRouter model ids need a vendor prefix, e.g. "openai/gpt-4o-mini".
        if (isOpenRouter() && !m.isEmpty() && !m.contains("/")) {
            return "openai/" + m;
        }
        return m;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getMaxTokensParam() {
        // OpenRouter documents "max_tokens"; OpenAI accepts "max_completion_tokens".
        if (isOpenRouter()) {
            return "max_tokens";
        }
        return maxTokensParam == null || maxTokensParam.isBlank() ? "max_tokens" : maxTokensParam;
    }

    public void setMaxTokensParam(String maxTokensParam) {
        this.maxTokensParam = maxTokensParam;
    }

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public void setConnectTimeoutMs(int connectTimeoutMs) {
        this.connectTimeoutMs = Math.max(500, connectTimeoutMs);
    }

    public int getReadTimeoutMs() {
        return readTimeoutMs;
    }

    public void setReadTimeoutMs(int readTimeoutMs) {
        this.readTimeoutMs = Math.max(1000, readTimeoutMs);
    }

    public int getMaxOutputTokens() {
        return maxOutputTokens;
    }

    public void setMaxOutputTokens(int maxOutputTokens) {
        this.maxOutputTokens = Math.max(100, maxOutputTokens);
    }

    public int getMaxContextMessages() {
        return maxContextMessages;
    }

    public void setMaxContextMessages(int maxContextMessages) {
        this.maxContextMessages = Math.max(2, maxContextMessages);
    }

    public int getMaxToolRounds() {
        return maxToolRounds;
    }

    public void setMaxToolRounds(int maxToolRounds) {
        this.maxToolRounds = Math.max(0, Math.min(maxToolRounds, 5));
    }

    public int getMaxToolResults() {
        return maxToolResults;
    }

    public void setMaxToolResults(int maxToolResults) {
        this.maxToolResults = Math.max(1, Math.min(maxToolResults, 15));
    }

    public int getMaxReplyChars() {
        return maxReplyChars;
    }

    public void setMaxReplyChars(int maxReplyChars) {
        this.maxReplyChars = Math.max(200, maxReplyChars);
    }

    public int getRateLimitPerMinute() {
        return rateLimitPerMinute;
    }

    public void setRateLimitPerMinute(int rateLimitPerMinute) {
        this.rateLimitPerMinute = Math.max(1, rateLimitPerMinute);
    }

    public int getRateLimitPerDay() {
        return rateLimitPerDay;
    }

    public void setRateLimitPerDay(int rateLimitPerDay) {
        this.rateLimitPerDay = Math.max(1, rateLimitPerDay);
    }

    public int getMaxOpenTickets() {
        return maxOpenTickets;
    }

    public void setMaxOpenTickets(int maxOpenTickets) {
        this.maxOpenTickets = Math.max(1, maxOpenTickets);
    }

    public static class Language {
        private String code;
        private String name;
        private String nativeName;

        public Language() {
        }

        public Language(String code, String name, String nativeName) {
            this.code = code;
            this.name = name;
            this.nativeName = nativeName;
        }

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getNativeName() {
            return nativeName;
        }

        public void setNativeName(String nativeName) {
            this.nativeName = nativeName;
        }
    }

    static List<Language> defaultLanguages() {
        List<Language> list = new ArrayList<>();
        list.add(new Language("en", "English", "English"));
        list.add(new Language("ta", "Tamil", "\u0BA4\u0BAE\u0BBF\u0BB4\u0BCD"));
        list.add(new Language("hi", "Hindi", "\u0939\u093F\u0928\u094D\u0926\u0940"));
        list.add(new Language("te", "Telugu", "\u0C24\u0C46\u0C32\u0C41\u0C17\u0C41"));
        list.add(new Language("ml", "Malayalam", "\u0D2E\u0D32\u0D2F\u0D3E\u0D33\u0D02"));
        list.add(new Language("kn", "Kannada", "\u0C95\u0CA8\u0CCD\u0CA8\u0CA1"));
        list.add(new Language("bn", "Bengali", "\u09AC\u09BE\u0982\u09B2\u09BE"));
        list.add(new Language("mr", "Marathi", "\u092E\u0930\u093E\u0920\u0940"));
        list.add(new Language("gu", "Gujarati", "\u0A97\u0AC1\u0A9C\u0AB0\u0ABE\u0AA4\u0AC0"));
        list.add(new Language("pa", "Punjabi", "\u0A2A\u0A70\u0A1C\u0A3E\u0A2C\u0A40"));
        list.add(new Language("or", "Odia", "\u0B13\u0B21\u0B3C\u0B3F\u0B06"));
        list.add(new Language("ur", "Urdu", "\u0627\u0631\u062F\u0648"));
        return list;
    }
}