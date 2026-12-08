package com.indocampas.indoestate.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import com.indocampas.indoestate.ai.repository.AiRateLimiter;
import com.indocampas.indoestate.ai.config.AiProperties;
import com.indocampas.indoestate.ai.dto.CreateSessionRequest;
import com.indocampas.indoestate.ai.dto.MessageView;
import com.indocampas.indoestate.ai.dto.PageView;
import com.indocampas.indoestate.ai.dto.SessionView;
import com.indocampas.indoestate.ai.model.AiChatMessage;
import com.indocampas.indoestate.ai.model.AiChatSession;
import com.indocampas.indoestate.ai.repository.AiChatMessageRepository;
import com.indocampas.indoestate.ai.repository.AiChatSessionRepository;
import com.indocampas.indoestate.users.model.User;
import com.indocampas.indoestate.users.repository.UserRepository;

class AiChatServiceTest {

    private AiChatSessionRepository sessions;
    private AiChatMessageRepository messages;
    private UserRepository users;
    private AiProperties properties;
    private AiChatService service;

    private final AiPrincipal alice = new AiPrincipal("u-alice", "alice@example.com", "BUYER", "Alice");
    private final AiPrincipal bob = new AiPrincipal("u-bob", "bob@example.com", "SELLER", "Bob");

    @BeforeEach
    void setUp() {
        sessions = mock(AiChatSessionRepository.class);
        messages = mock(AiChatMessageRepository.class);
        users = mock(UserRepository.class);
        properties = new AiProperties();

        AiLanguageService languageService = new AiLanguageService(properties);
        AiMessageSanitizer messageSanitizer = new AiMessageSanitizer(properties);

        AiProviderClient providerClient = mock(AiProviderClient.class);
        AiPromptService promptService = mock(AiPromptService.class);
        AiToolService toolService = mock(AiToolService.class);
        AiRateLimiter rateLimiter = mock(AiRateLimiter.class);

        service = new AiChatService(
                sessions,
                messages,
                users,
                languageService,
                messageSanitizer,
                properties,
                providerClient,
                promptService,
                toolService,
                rateLimiter);

        when(sessions.save(any(AiChatSession.class))).thenAnswer(inv -> {
            AiChatSession s = inv.getArgument(0);
            s.setId("s-1");
            return s;
        });
    }

    private Jwt jwt(String subject, List<String> roles, String userId) {
        Jwt.Builder b = Jwt.withTokenValue("t").header("alg", "HS256").subject(subject).claim("roles", roles)
                .claim("name", "Test User");
        if (userId != null)
            b.claim("userId", userId);
        return b.build();
    }

    private AiChatSession sessionOf(String id, String userId) {
        AiChatSession s = new AiChatSession();
        s.setId(id);
        s.setUserId(userId);
        s.setStatus(AiChatSession.ACTIVE);
        s.setTitle("t");
        s.setCreatedAt(Instant.now());
        s.setUpdatedAt(Instant.now());
        return s;
    }

    @Test
    void principalUsesRoleAndUserIdFromTheToken() {
        AiPrincipal p = service.principal(jwt("a@b.com", List.of("SELLER"), "u-1"));
        assertThat(p.userId()).isEqualTo("u-1");
        assertThat(p.mode()).isEqualTo("SELLER");
        assertThat(p.email()).isEqualTo("a@b.com");
    }

    @Test
    void principalFallsBackToTheUserRecordForOldTokens() {
        User u = new User();
        u.setId("u-from-db");
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(u));
        assertThat(service.principal(jwt("a@b.com", List.of("BUYER"), null)).userId()).isEqualTo("u-from-db");
    }

    @Test
    void adminsAndUnknownRolesAreRejected() {
        assertThatThrownBy(() -> service.principal(jwt("a@b.com", List.of("ADMIN"), "u-1")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        assertThatThrownBy(() -> service.principal(jwt("a@b.com", List.of(), "u-1")))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void unknownUserWithOldTokenMustLogInAgain() {
        when(users.findByEmail(anyString())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.principal(jwt("ghost@b.com", List.of("BUYER"), null)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void newSessionTakesModeFromThePrincipalNotFromTheRequest() {
        SessionView v = service.createSession(bob, new CreateSessionRequest("Add my land", "TA"));
        assertThat(v.activeMode()).isEqualTo("SELLER");
        assertThat(v.preferredLanguage()).isEqualTo("ta");
        assertThat(v.title()).isEqualTo("Add my land");
        assertThat(v.messageCount()).isZero();
    }

    @Test
    void emptyRequestGivesDefaults() {
        SessionView v = service.createSession(alice, null);
        assertThat(v.title()).isEqualTo("New conversation");
        assertThat(v.preferredLanguage()).isEqualTo("en");
        assertThat(v.activeMode()).isEqualTo("BUYER");
    }

    @Test
    void unsupportedLanguageFallsBackToDefault() {
        assertThat(service.createSession(alice, new CreateSessionRequest(null, "klingon")).preferredLanguage())
                .isEqualTo("en");
    }

    @Test
    void sessionLimitIsEnforced() {
        properties.setMaxSessionsPerUser(2);
        when(sessions.countByUserIdAndStatus("u-alice", AiChatSession.ACTIVE)).thenReturn(2L);
        assertThatThrownBy(() -> service.createSession(alice, null)).isInstanceOfSatisfying(
                ResponseStatusException.class, e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(sessions, never()).save(any());
    }

    @Test
    void userCannotReadAnotherUsersMessages() {
        when(sessions.findByIdAndUserId("s-bob", "u-alice")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.listMessages(alice, "s-bob", 0, 30)).isInstanceOfSatisfying(
                ResponseStatusException.class, e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(messages, never()).findBySessionIdAndUserIdOrderByCreatedAtDesc(anyString(), anyString(),
                any(Pageable.class));
    }

    @Test
    void userCannotDeleteAnotherUsersSession() {
        when(sessions.findByIdAndUserId("s-bob", "u-alice")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.deleteSession(alice, "s-bob")).isInstanceOf(ResponseStatusException.class);
        verify(messages, never()).deleteBySessionIdAndUserId(anyString(), anyString());
        verify(sessions, never()).delete(any(AiChatSession.class));
    }

    @Test
    void ownerReadsMessagesAndTheLookupAlwaysIncludesTheUserId() {
        when(sessions.findByIdAndUserId("s-1", "u-alice")).thenReturn(Optional.of(sessionOf("s-1", "u-alice")));
        AiChatMessage m = new AiChatMessage();
        m.setId("m-1");
        m.setSessionId("s-1");
        m.setUserId("u-alice");
        m.setSender(AiChatMessage.SENDER_USER);
        m.setMessage("hello");
        when(messages.findBySessionIdAndUserIdOrderByCreatedAtDesc(eq("s-1"), eq("u-alice"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(m), PageRequest.of(0, 30), 1));

        PageView<MessageView> page = service.listMessages(alice, "s-1", 0, 30);
        assertThat(page.items()).hasSize(1);
        assertThat(page.items().get(0).message()).isEqualTo("hello");
        assertThat(page.hasNext()).isFalse();
        verify(sessions).findByIdAndUserId("s-1", "u-alice");
    }

    @Test
    void deleteRemovesMessagesThenSession() {
        AiChatSession s = sessionOf("s-1", "u-alice");
        when(sessions.findByIdAndUserId("s-1", "u-alice")).thenReturn(Optional.of(s));
        service.deleteSession(alice, "s-1");
        verify(messages).deleteBySessionIdAndUserId("s-1", "u-alice");
        verify(sessions).delete(s);
    }

    @Test
    void archivedSessionsAreTreatedAsMissing() {
        AiChatSession s = sessionOf("s-1", "u-alice");
        s.setStatus("ARCHIVED");
        when(sessions.findByIdAndUserId("s-1", "u-alice")).thenReturn(Optional.of(s));
        assertThatThrownBy(() -> service.listMessages(alice, "s-1", 0, 30))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void pageSizeIsClampedAndNegativePagesBecomeZero() {
        properties.setMaxPageSize(50);
        when(sessions.findByUserIdAndStatusOrderByUpdatedAtDesc(anyString(), anyString(), any(Pageable.class)))
                .thenAnswer(inv -> new PageImpl<AiChatSession>(List.of(), inv.getArgument(2), 0));
        PageView<SessionView> v = service.listSessions(alice, -5, 10_000);
        assertThat(v.size()).isEqualTo(50);
        assertThat(v.page()).isZero();
        PageView<SessionView> small = service.listSessions(alice, 2, 0);
        assertThat(small.size()).isEqualTo(1);
        assertThat(small.page()).isEqualTo(2);
    }

    @Test
    void sessionsAreListedOnlyForTheCallingUser() {
        when(sessions.findByUserIdAndStatusOrderByUpdatedAtDesc(eq("u-alice"), eq(AiChatSession.ACTIVE),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sessionOf("s-1", "u-alice")), PageRequest.of(0, 20), 1));
        assertThat(service.listSessions(alice, 0, 20).items()).hasSize(1);
        verify(sessions, never()).findByUserIdAndStatusOrderByUpdatedAtDesc(eq("u-bob"), anyString(),
                any(Pageable.class));
    }
}
