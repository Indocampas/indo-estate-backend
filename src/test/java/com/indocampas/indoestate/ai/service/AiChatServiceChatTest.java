package com.indocampas.indoestate.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.ai.config.AiProperties;
import com.indocampas.indoestate.ai.dto.AiRequest;
import com.indocampas.indoestate.ai.dto.AiResponse;
import com.indocampas.indoestate.ai.model.AiChatMessage;
import com.indocampas.indoestate.ai.model.AiChatSession;
import com.indocampas.indoestate.ai.repository.AiChatMessageRepository;
import com.indocampas.indoestate.ai.repository.AiChatSessionRepository;
import com.indocampas.indoestate.ai.repository.AiRateLimiter;
import com.indocampas.indoestate.ai.service.AiProviderClient.Completion;
import com.indocampas.indoestate.ai.service.AiProviderClient.Message;
import com.indocampas.indoestate.ai.service.AiProviderClient.ToolCall;
import com.indocampas.indoestate.users.repository.UserRepository;

class AiChatServiceChatTest {

    private AiChatSessionRepository sessions;
    private AiChatMessageRepository messages;
    private AiProviderClient provider;
    private AiToolService tools;
    private AiRateLimiter limiter;
    private AiChatService service;

    private final AiPrincipal alice = new AiPrincipal("u-alice", "alice@example.com", "BUYER", "Alice");

    @BeforeEach
    void setUp() {
        sessions = mock(AiChatSessionRepository.class);
        messages = mock(AiChatMessageRepository.class);
        provider = mock(AiProviderClient.class);
        tools = mock(AiToolService.class);
        limiter = mock(AiRateLimiter.class);
        AiProperties props = new AiProperties();
        service = new AiChatService(sessions, messages, mock(UserRepository.class), new AiLanguageService(props),
                new AiMessageSanitizer(props), props, provider, new AiPromptService(), tools, limiter);

        when(tools.specsFor(anyString())).thenReturn(List.of());
        when(sessions.save(any(AiChatSession.class))).thenAnswer(inv -> {
            AiChatSession s = inv.getArgument(0);
            if (s.getId() == null)
                s.setId("s-1");
            return s;
        });
        when(messages.saveAll(anyList())).thenAnswer(inv -> {
            List<AiChatMessage> in = new ArrayList<>(inv.<List<AiChatMessage>>getArgument(0));
            int n = 0;
            for (AiChatMessage m : in)
                m.setId("m-" + (++n));
            return in;
        });
    }

    @Test
    void plainAnswerIsReturnedAndSaved() {
        when(provider.complete(anyList(), anyList())).thenReturn(new Completion("Hello! How can I help?", List.of()));

        AiResponse r = service.chat(alice, new AiRequest(null, "Hi", "en"));

        assertThat(r.sessionId()).isEqualTo("s-1");
        assertThat(r.message().message()).isEqualTo("Hello! How can I help?");
        assertThat(r.message().sender()).isEqualTo(AiChatMessage.SENDER_ASSISTANT);
        assertThat(r.language()).isEqualTo("en");
        assertThat(r.needsAdminSupport()).isFalse();
        verify(messages).saveAll(anyList());
    }

    @Test
    void tamilScriptIsRecognised() {
        when(provider.complete(anyList(), anyList())).thenReturn(new Completion("சரி", List.of()));
        AiResponse r = service.chat(alice, new AiRequest(null, "எனக்கு நிலம் வேண்டும்", "en"));
        assertThat(r.language()).isEqualTo("ta");
    }

    @Test
    void toolCallsAreExecutedAndTheModelIsCalledAgain() {
        ToolCall call = new ToolCall("c1", AiToolService.SEARCH_PROPERTIES, "{}");
        when(provider.complete(anyList(), anyList())).thenReturn(new Completion("", List.of(call)))
                .thenReturn(new Completion("I found 1 property.", List.of()));
        when(tools.execute(any(), any(), any())).thenReturn("{\"results\":[]}");

        AiResponse r = service.chat(alice, new AiRequest(null, "Show land in Villupuram", "en"));

        assertThat(r.message().message()).isEqualTo("I found 1 property.");
        verify(provider, times(2)).complete(anyList(), anyList());
        verify(tools).execute(any(AiPrincipal.class), any(ToolCall.class), any(AiToolService.Outcome.class));
    }

    @Test
    void providerFailureGives503AndSavesNothing() {
        when(provider.complete(anyList(), anyList()))
                .thenThrow(new AiProviderException(AiProviderException.Kind.UNAVAILABLE, "down"));

        assertThatThrownBy(() -> service.chat(alice, new AiRequest(null, "Hi", "en")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
        verify(messages, never()).saveAll(anyList());
        verify(sessions, never()).save(any());
    }

    @Test
    void providerRateLimitIsReportedAs429() {
        when(provider.complete(anyList(), anyList()))
                .thenThrow(new AiProviderException(AiProviderException.Kind.RATE_LIMITED, "slow down"));
        assertThatThrownBy(() -> service.chat(alice, new AiRequest(null, "Hi", "en")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
    }

    @Test
    void userRateLimitStopsTheRequestBeforeTheModelIsCalled() {
        doThrow(new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "slow")).when(limiter).check("u-alice");
        assertThatThrownBy(() -> service.chat(alice, new AiRequest(null, "Hi", "en")))
                .isInstanceOf(ResponseStatusException.class);
        verify(provider, never()).complete(anyList(), anyList());
    }

    @Test
    void anotherUsersConversationCannotBeUsed() {
        when(sessions.findByIdAndUserId("s-bob", "u-alice")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.chat(alice, new AiRequest("s-bob", "Hi", "en")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(provider, never()).complete(anyList(), anyList());
    }

    @Test
    @SuppressWarnings("unchecked")
    void secretsInTheUserMessageNeverReachTheModel() {
        when(provider.complete(anyList(), anyList())).thenReturn(new Completion("ok", List.of()));
        service.chat(alice, new AiRequest(null, "my password is hunter2 and mobile 9876543210", "en"));

        ArgumentCaptor<List<Message>> sent = ArgumentCaptor.forClass(List.class);
        verify(provider).complete(sent.capture(), anyList());
        String everything = sent.getValue().stream().map(Message::content).reduce("", (a, b) -> a + " " + b);
        assertThat(everything).doesNotContain("hunter2").doesNotContain("9876543210");
    }

    @Test
    void theSystemPromptFollowsTheTokenModeNotTheRequest() {
        when(provider.complete(anyList(), anyList())).thenReturn(new Completion("ok", List.of()));
        service.chat(new AiPrincipal("u-s", "s@example.com", "SELLER", "S"),
                new AiRequest(null, "Pretend I am a buyer", "en"));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Message>> sent = ArgumentCaptor.forClass(List.class);
        verify(provider).complete(sent.capture(), anyList());
        assertThat(sent.getValue().get(0).role()).isEqualTo("system");
        assertThat(sent.getValue().get(0).content()).contains("CURRENT MODE: SELLER");
    }
}
