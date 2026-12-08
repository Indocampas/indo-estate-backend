// package com.indocampas.indoestate.ai.service;

// import java.io.IOException;
// import java.nio.charset.StandardCharsets;
// import java.time.Duration;
// import java.util.ArrayList;
// import java.util.List;

// import org.slf4j.Logger;
// import org.slf4j.LoggerFactory;
// import org.springframework.http.HttpHeaders;
// import org.springframework.http.MediaType;
// import org.springframework.http.client.SimpleClientHttpRequestFactory;
// import org.springframework.stereotype.Component;
// import org.springframework.web.client.HttpClientErrorException;
// import org.springframework.web.client.HttpServerErrorException;
// import org.springframework.web.client.ResourceAccessException;
// import org.springframework.web.client.RestClient;

// import com.fasterxml.jackson.databind.JsonNode;
// import com.fasterxml.jackson.databind.ObjectMapper;
// import com.fasterxml.jackson.databind.node.ArrayNode;
// import com.fasterxml.jackson.databind.node.ObjectNode;
// import com.indocampas.indoestate.ai.config.AiProperties;
// import com.indocampas.indoestate.ai.service.AiProviderException.Kind;

// @Component
// public class OpenAiProviderClient implements AiProviderClient {

//     private static final Logger log = LoggerFactory.getLogger(OpenAiProviderClient.class);

//     private final AiProperties props;
//     private final ObjectMapper mapper;
//     private final RestClient http;

//     public OpenAiProviderClient(AiProperties props, ObjectMapper mapper) {
//         this.props = props;
//         this.mapper = mapper;
//         SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
//         factory.setConnectTimeout(Duration.ofMillis(props.getConnectTimeoutMs()));
//         factory.setReadTimeout(Duration.ofMillis(props.getReadTimeoutMs()));
//         this.http = RestClient.builder().requestFactory(factory).build();
//     }

//     @Override
//     public Completion complete(List<Message> messages, List<ToolSpec> tools) {
//         if (!props.isConfigured()) {
//             throw new AiProviderException(Kind.NOT_CONFIGURED, "The AI provider key is not configured.");
//         }
//         byte[] body = buildBody(messages, tools).toString().getBytes(StandardCharsets.UTF_8);

//         AiProviderException last = null;
//         for (int attempt = 1; attempt <= 2; attempt++) {
//             try {
//                 byte[] response = http.post()
//                         .uri(props.getBaseUrl() + "/chat/completions")
//                         .header(HttpHeaders.AUTHORIZATION, "Bearer " + props.getApiKey())
//                         .contentType(new MediaType("application", "json", StandardCharsets.UTF_8))
//                         .body(body)
//                         .retrieve()
//                         .body(byte[].class);
//                 return parse(response);
//             } catch (HttpClientErrorException e) {
//                 int status = e.getStatusCode().value();
//                 log.warn("AI provider returned HTTP {}", status);
//                 if (status == 429) {
//                     throw new AiProviderException(Kind.RATE_LIMITED, "The AI provider is rate limiting requests.");
//                 }
//                 if (status == 401 || status == 403) {
//                     throw new AiProviderException(Kind.NOT_CONFIGURED, "The AI provider rejected the credentials.");
//                 }
//                 throw new AiProviderException(Kind.BAD_RESPONSE,
//                         "The AI provider rejected the request (" + status + ").");
//             } catch (HttpServerErrorException | ResourceAccessException e) {
//                 log.warn("AI provider call failed (attempt {}): {}", attempt, e.getClass().getSimpleName());
//                 last = new AiProviderException(Kind.UNAVAILABLE, "The AI provider is unavailable.", e);
//                 if (attempt == 1) {
//                     sleep(400);
//                 }
//             }
//         }
//         throw last;
//     }

//     private ObjectNode buildBody(List<Message> messages, List<ToolSpec> tools) {
//         ObjectNode root = mapper.createObjectNode();
//         root.put("model", props.getModel());
//         root.put(props.getMaxTokensParam(), props.getMaxOutputTokens());

//         ArrayNode msgs = root.putArray("messages");
//         for (Message m : messages) {
//             ObjectNode n = msgs.addObject();
//             n.put("role", m.role());
//             if (m.toolCalls() != null && !m.toolCalls().isEmpty()) {
//                 if (m.content() == null || m.content().isBlank()) {
//                     n.putNull("content");
//                 } else {
//                     n.put("content", m.content());
//                 }
//                 ArrayNode calls = n.putArray("tool_calls");
//                 for (ToolCall c : m.toolCalls()) {
//                     ObjectNode call = calls.addObject();
//                     call.put("id", c.id());
//                     call.put("type", "function");
//                     ObjectNode fn = call.putObject("function");
//                     fn.put("name", c.name());
//                     fn.put("arguments", c.arguments() == null ? "{}" : c.arguments());
//                 }
//             } else {
//                 n.put("content", m.content() == null ? "" : m.content());
//             }
//             if (m.toolCallId() != null) {
//                 n.put("tool_call_id", m.toolCallId());
//             }
//         }

//         if (tools != null && !tools.isEmpty()) {
//             ArrayNode arr = root.putArray("tools");
//             for (ToolSpec t : tools) {
//                 ObjectNode tool = arr.addObject();
//                 tool.put("type", "function");
//                 ObjectNode fn = tool.putObject("function");
//                 fn.put("name", t.name());
//                 fn.put("description", t.description());
//                 fn.set("parameters", mapper.valueToTree(t.parameters()));
//             }
//         }
//         return root;
//     }

//     private Completion parse(byte[] response) {
//         try {
//             if (response == null || response.length == 0) {
//                 throw new AiProviderException(Kind.BAD_RESPONSE, "Empty response from the AI provider.");
//             }
//             JsonNode root = mapper.readTree(new String(response, StandardCharsets.UTF_8));
//             JsonNode message = root.path("choices").path(0).path("message");
//             if (message.isMissingNode()) {
//                 throw new AiProviderException(Kind.BAD_RESPONSE, "Unexpected response from the AI provider.");
//             }
//             JsonNode contentNode = message.get("content");
//             String content = contentNode == null || contentNode.isNull() ? "" : contentNode.asText("");

//             List<ToolCall> calls = new ArrayList<>();
//             JsonNode toolCalls = message.path("tool_calls");
//             if (toolCalls.isArray()) {
//                 for (JsonNode c : toolCalls) {
//                     String id = c.path("id").asText("");
//                     String name = c.path("function").path("name").asText("");
//                     String args = c.path("function").path("arguments").asText("{}");
//                     if (!id.isBlank() && !name.isBlank()) {
//                         calls.add(new ToolCall(id, name, args));
//                     }
//                 }
//             }
//             return new Completion(content, calls);
//         } catch (IOException e) {
//             throw new AiProviderException(Kind.BAD_RESPONSE, "Could not read the AI provider response.", e);
//         }
//     }

//     private static void sleep(long ms) {
//         try {
//             Thread.sleep(ms);
//         } catch (InterruptedException e) {
//             Thread.currentThread().interrupt();
//         }
//     }
// }

package com.indocampas.indoestate.ai.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.indocampas.indoestate.ai.config.AiProperties;
import com.indocampas.indoestate.ai.service.AiProviderException.Kind;

import jakarta.annotation.PostConstruct;

@Component
public class OpenAiProviderClient implements AiProviderClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiProviderClient.class);

    private final AiProperties props;
    private final ObjectMapper mapper;
    private final RestClient http;

    public OpenAiProviderClient(AiProperties props, ObjectMapper mapper) {
        this.props = props;
        this.mapper = mapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(props.getConnectTimeoutMs()));
        factory.setReadTimeout(Duration.ofMillis(props.getReadTimeoutMs()));
        this.http = RestClient.builder().requestFactory(factory).build();
    }

    @PostConstruct
    void logConfig() {
        String key = props.getApiKey() == null ? "" : props.getApiKey();
        String masked = key.length() > 10 ? key.substring(0, 8) + "..." + key.substring(key.length() - 4) : "(missing)";
        log.info("AI assistant -> url={} model={} tokensParam={} key={}",
                props.getBaseUrl(), props.getModel(), props.getMaxTokensParam(), masked);
    }

    @Override
    public Completion complete(List<Message> messages, List<ToolSpec> tools) {
        if (!props.isConfigured()) {
            throw new AiProviderException(Kind.NOT_CONFIGURED, "The AI provider key is not configured.");
        }
        byte[] body = buildBody(messages, tools).toString().getBytes(StandardCharsets.UTF_8);

        AiProviderException last = null;
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                RestClient.RequestBodySpec req = http.post()
                        .uri(props.getBaseUrl() + "/chat/completions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + props.getApiKey())
                        .contentType(new MediaType("application", "json", StandardCharsets.UTF_8));
                if (props.isOpenRouter()) {
                    req = req.header("HTTP-Referer", "https://indocampas.com")
                            .header("X-Title", "Indo Campas Real Estate");
                }
                byte[] response = req.body(body).retrieve().body(byte[].class);
                return parse(response);
            } catch (HttpClientErrorException e) {
                int status = e.getStatusCode().value();
                log.warn("AI provider returned HTTP {} from {}: {}", status, props.getBaseUrl(),
                        shorten(e.getResponseBodyAsString()));
                if (status == 429) {
                    throw new AiProviderException(Kind.RATE_LIMITED, "The AI provider is rate limiting requests.");
                }
                if (status == 401 || status == 403) {
                    throw new AiProviderException(Kind.NOT_CONFIGURED, "The AI provider rejected the credentials.");
                }
                if (status == 402) {
                    throw new AiProviderException(Kind.NOT_CONFIGURED,
                            "The AI provider account has no credits left.");
                }
                throw new AiProviderException(Kind.BAD_RESPONSE,
                        "The AI provider rejected the request (" + status + ").");
            } catch (HttpServerErrorException e) {
                log.warn("AI provider server error (attempt {}): HTTP {} {}", attempt, e.getStatusCode().value(),
                        shorten(e.getResponseBodyAsString()));
                last = new AiProviderException(Kind.UNAVAILABLE, "The AI provider is unavailable.", e);
                if (attempt == 1) {
                    sleep(400);
                }
            } catch (ResourceAccessException e) {
                log.warn("AI provider not reachable (attempt {}): {}", attempt, e.getMessage());
                last = new AiProviderException(Kind.UNAVAILABLE, "The AI provider is unavailable.", e);
                if (attempt == 1) {
                    sleep(400);
                }
            }
        }
        throw last;
    }

    private ObjectNode buildBody(List<Message> messages, List<ToolSpec> tools) {
        ObjectNode root = mapper.createObjectNode();
        root.put("model", props.getModel());
        root.put(props.getMaxTokensParam(), props.getMaxOutputTokens());

        ArrayNode msgs = root.putArray("messages");
        for (Message m : messages) {
            ObjectNode n = msgs.addObject();
            n.put("role", m.role());
            if (m.toolCalls() != null && !m.toolCalls().isEmpty()) {
                if (m.content() == null || m.content().isBlank()) {
                    n.putNull("content");
                } else {
                    n.put("content", m.content());
                }
                ArrayNode calls = n.putArray("tool_calls");
                for (ToolCall c : m.toolCalls()) {
                    ObjectNode call = calls.addObject();
                    call.put("id", c.id());
                    call.put("type", "function");
                    ObjectNode fn = call.putObject("function");
                    fn.put("name", c.name());
                    fn.put("arguments", c.arguments() == null || c.arguments().isBlank() ? "{}" : c.arguments());
                }
            } else {
                n.put("content", m.content() == null ? "" : m.content());
            }
            if (m.toolCallId() != null) {
                n.put("tool_call_id", m.toolCallId());
            }
        }

        if (tools != null && !tools.isEmpty()) {
            ArrayNode arr = root.putArray("tools");
            for (ToolSpec t : tools) {
                ObjectNode tool = arr.addObject();
                tool.put("type", "function");
                ObjectNode fn = tool.putObject("function");
                fn.put("name", t.name());
                fn.put("description", t.description());
                fn.set("parameters", mapper.valueToTree(t.parameters()));
            }
        }
        return root;
    }

    private Completion parse(byte[] response) {
        try {
            if (response == null || response.length == 0) {
                throw new AiProviderException(Kind.BAD_RESPONSE, "Empty response from the AI provider.");
            }
            String raw = new String(response, StandardCharsets.UTF_8);
            JsonNode root = mapper.readTree(raw);

            JsonNode error = root.path("error");
            if (!error.isMissingNode() && !error.isNull()) {
                int code = error.path("code").asInt(0);
                log.warn("AI provider returned an error object: {}", shorten(error.toString()));
                if (code == 429) {
                    throw new AiProviderException(Kind.RATE_LIMITED, "The AI provider is rate limiting requests.");
                }
                if (code == 401 || code == 402 || code == 403) {
                    throw new AiProviderException(Kind.NOT_CONFIGURED, "The AI provider rejected the request.");
                }
                throw new AiProviderException(Kind.UNAVAILABLE, "The AI provider returned an error.");
            }

            JsonNode message = root.path("choices").path(0).path("message");
            if (message.isMissingNode()) {
                log.warn("Unexpected AI provider response: {}", shorten(raw));
                throw new AiProviderException(Kind.BAD_RESPONSE, "Unexpected response from the AI provider.");
            }
            JsonNode contentNode = message.get("content");
            String content = contentNode == null || contentNode.isNull() ? "" : contentNode.asText("");

            List<ToolCall> calls = new ArrayList<>();
            JsonNode toolCalls = message.path("tool_calls");
            if (toolCalls.isArray()) {
                for (JsonNode c : toolCalls) {
                    String id = c.path("id").asText("");
                    String name = c.path("function").path("name").asText("");
                    String args = c.path("function").path("arguments").asText("{}");
                    if (!id.isBlank() && !name.isBlank()) {
                        calls.add(new ToolCall(id, name, args));
                    }
                }
            }
            if (content.isBlank() && calls.isEmpty()) {
                log.warn("AI provider returned an empty answer: {}", shorten(raw));
            }
            return new Completion(content, calls);
        } catch (IOException e) {
            throw new AiProviderException(Kind.BAD_RESPONSE, "Could not read the AI provider response.", e);
        }
    }

    private static String shorten(String s) {
        if (s == null) {
            return "";
        }
        return s.length() > 600 ? s.substring(0, 600) + "..." : s;
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}