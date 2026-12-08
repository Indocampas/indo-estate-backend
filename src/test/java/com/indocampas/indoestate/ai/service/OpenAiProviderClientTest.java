package com.indocampas.indoestate.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.indocampas.indoestate.ai.config.AiProperties;
import com.indocampas.indoestate.ai.service.AiProviderClient.Completion;
import com.indocampas.indoestate.ai.service.AiProviderClient.Message;
import com.indocampas.indoestate.ai.service.AiProviderClient.ToolSpec;
import com.sun.net.httpserver.HttpServer;

class OpenAiProviderClientTest {

    private HttpServer server;
    private final AtomicReference<String> authHeader = new AtomicReference<>();
    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private final AtomicInteger calls = new AtomicInteger();
    private volatile int status = 200;
    private volatile String responseBody = "{}";

    private AiProperties props;
    private OpenAiProviderClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            calls.incrementAndGet();
            authHeader.set(exchange.getRequestHeaders().getFirst("Authorization"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] out = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(status, out.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(out);
            }
        });
        server.start();

        props = new AiProperties();
        props.setApiKey("test-key");
        props.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/v1");
        props.setConnectTimeoutMs(1000);
        props.setReadTimeoutMs(5000);
        client = new OpenAiProviderClient(props, new ObjectMapper());
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private void expectKind(AiProviderException.Kind kind, Runnable call) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(AiProviderException.class,
                e -> {
                    assertThat(e.kind()).isEqualTo(kind);
                    assertThat(e.getMessage()).doesNotContain("test-key");
                });
    }

    private Completion ask() {
        return client.complete(List.of(Message.system("sys"), Message.user("வீடு வேண்டும்")),
                List.of(new ToolSpec("search_properties", "Search", Map.of("type", "object"))));
    }

    @Test
    void sendsTheKeyModelToolsAndUtf8TextAndParsesTheAnswer() {
        responseBody = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"வணக்கம்\"}}]}";

        Completion c = ask();

        assertThat(c.content()).isEqualTo("வணக்கம்");
        assertThat(c.hasToolCalls()).isFalse();
        assertThat(authHeader.get()).isEqualTo("Bearer test-key");
        assertThat(requestBody.get()).contains("\"model\":\"" + props.getModel() + "\"")
                .contains("வீடு வேண்டும்").contains("\"tools\"").contains("search_properties")
                .contains(props.getMaxTokensParam());
    }

    @Test
    void parsesToolCallsWhenContentIsNull() {
        responseBody = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":null,\"tool_calls\":["
                + "{\"id\":\"call_1\",\"type\":\"function\",\"function\":{\"name\":\"search_properties\","
                + "\"arguments\":\"{\\\"locality\\\":\\\"Chennai\\\"}\"}}]}}]}";

        Completion c = ask();

        assertThat(c.hasToolCalls()).isTrue();
        assertThat(c.toolCalls().get(0).id()).isEqualTo("call_1");
        assertThat(c.toolCalls().get(0).name()).isEqualTo("search_properties");
        assertThat(c.toolCalls().get(0).arguments()).contains("Chennai");
        assertThat(c.content()).isEmpty();
    }

    @Test
    void rateLimitFromTheProviderIsReportedWithoutRetrying() {
        status = 429;
        responseBody = "{\"error\":\"slow down\"}";
        expectKind(AiProviderException.Kind.RATE_LIMITED, this::ask);
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    void rejectedCredentialsAreReportedAsNotConfigured() {
        status = 401;
        expectKind(AiProviderException.Kind.NOT_CONFIGURED, this::ask);
    }

    @Test
    void serverErrorsAreRetriedOnceThenReportedAsUnavailable() {
        status = 500;
        expectKind(AiProviderException.Kind.UNAVAILABLE, this::ask);
        assertThat(calls.get()).isEqualTo(2);
    }

    @Test
    void aMissingKeyFailsWithoutCallingTheProvider() {
        props.setApiKey("");
        expectKind(AiProviderException.Kind.NOT_CONFIGURED, this::ask);
        assertThat(calls.get()).isZero();
    }

    @Test
    void anUnreadableAnswerIsABadResponse() {
        responseBody = "this is not json";
        expectKind(AiProviderException.Kind.BAD_RESPONSE, this::ask);
    }
}
