// package com.indocampas.indoestate.ai.service;

// import java.time.Instant;
// import java.util.ArrayList;
// import java.util.Collections;
// import java.util.List;

// import org.slf4j.Logger;
// import org.slf4j.LoggerFactory;
// import org.springframework.data.domain.PageRequest;
// import org.springframework.http.HttpStatus;
// import org.springframework.security.oauth2.jwt.Jwt;
// import org.springframework.stereotype.Service;
// import org.springframework.web.server.ResponseStatusException;
// import com.indocampas.indoestate.ai.repository.AiRateLimiter;
// import com.indocampas.indoestate.ai.service.AiProviderClient.Completion;
// import com.indocampas.indoestate.ai.service.AiProviderClient.Message;
// import com.indocampas.indoestate.ai.service.AiProviderClient.ToolCall;
// import com.indocampas.indoestate.ai.config.AiProperties;
// import com.indocampas.indoestate.ai.dto.CreateSessionRequest;
// import com.indocampas.indoestate.ai.dto.MessageView;
// import com.indocampas.indoestate.ai.dto.PageView;
// import com.indocampas.indoestate.ai.dto.SessionView;
// import com.indocampas.indoestate.ai.model.AiChatMessage;
// import com.indocampas.indoestate.ai.model.AiChatSession;
// import com.indocampas.indoestate.ai.repository.AiChatMessageRepository;
// import com.indocampas.indoestate.ai.repository.AiChatSessionRepository;
// import com.indocampas.indoestate.users.model.User;
// import com.indocampas.indoestate.users.repository.UserRepository;
// import com.indocampas.indoestate.ai.dto.AiRequest;
// import com.indocampas.indoestate.ai.dto.AiResponse;

// @Service
// public class AiChatService {

//     static final String DEFAULT_TITLE = "New conversation";
//     private static final Logger log = LoggerFactory.getLogger(AiChatService.class);
//     private static final int MAX_TOOL_CALLS_PER_ROUND = 4;

//     private final AiChatSessionRepository sessions;
//     private final AiChatMessageRepository messages;
//     private final UserRepository users;
//     private final AiLanguageService languages;
//     private final AiMessageSanitizer sanitizer;
//     private final AiProperties properties;
//     private final AiProviderClient provider;
//     private final AiPromptService prompts;
//     private final AiToolService tools;
//     private final AiRateLimiter rateLimiter;

//     public AiChatService(AiChatSessionRepository sessions, AiChatMessageRepository messages, UserRepository users,
//             AiLanguageService languages, AiMessageSanitizer sanitizer, AiProperties properties,
//             AiProviderClient provider, AiPromptService prompts, AiToolService tools, AiRateLimiter rateLimiter) {
//         this.sessions = sessions;
//         this.messages = messages;
//         this.users = users;
//         this.languages = languages;
//         this.sanitizer = sanitizer;
//         this.properties = properties;
//         this.provider = provider;
//         this.prompts = prompts;
//         this.tools = tools;
//         this.rateLimiter = rateLimiter;
//     }

//     public AiPrincipal principal(Jwt jwt) {
//         List<String> roles = jwt.getClaimAsStringList("roles");
//         String role = roles == null || roles.isEmpty() ? "" : roles.get(0);
//         if (!"BUYER".equals(role) && !"SELLER".equals(role)) {
//             throw new ResponseStatusException(HttpStatus.FORBIDDEN,
//                     "The assistant is available for Buyer and Seller accounts.");
//         }
//         String email = jwt.getSubject();
//         String userId = jwt.getClaimAsString("userId");
//         if (userId == null || userId.isBlank()) {
//             userId = users.findByEmail(email).map(User::getId)
//                     .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in again."));
//         }
//         String name = jwt.getClaimAsString("name");
//         return new AiPrincipal(userId, email, role, name == null ? "" : name);
//     }

//     public AiResponse chat(AiPrincipal user, AiRequest request) {
//         String text = sanitizer.clean(request.message());
//         if (text.isBlank()) {
//             throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please type a message.");
//         }
//         rateLimiter.check(user.userId());

//         boolean isNew = request.sessionId() == null || request.sessionId().isBlank();
//         AiChatSession session = isNew
//                 ? buildSession(user, new CreateSessionRequest(null, request.preferredLanguage()))
//                 : requireOwned(user, request.sessionId());

//         if (request.preferredLanguage() != null && !request.preferredLanguage().isBlank()) {
//             session.setPreferredLanguage(languages.normalize(request.preferredLanguage()));
//         }
//         String replyLanguage = request.preferredLanguage() != null && !request.preferredLanguage().isBlank()
//                 ? languages.normalize(request.preferredLanguage())
//                 : languages.detectReplyLanguage(text, session.getPreferredLanguage());

//         List<Message> conversation = new ArrayList<>();
//         conversation.add(Message.system(
//                 prompts.systemPrompt(user, replyLanguage, languageName(replyLanguage))));
//         if (!isNew) {
//             for (AiChatMessage m : recentHistory(user, session.getId())) {
//                 conversation.add(AiChatMessage.SENDER_USER.equals(m.getSender()) ? Message.user(m.getMessage())
//                         : Message.assistant(m.getMessage()));
//             }
//         }
//         conversation.add(Message.user(text));

//         AiToolService.Outcome outcome = new AiToolService.Outcome();
//         String reply = sanitizer.reply(runModel(user, conversation, outcome));
//         if (reply.isBlank()) {
//             throw unavailable();
//         }

//         Instant now = Instant.now();
//         session.setActiveMode(user.mode());
//         session.setMessageCount(session.getMessageCount() + 2);
//         session.setUpdatedAt(now);
//         if (DEFAULT_TITLE.equals(session.getTitle())) {
//             String title = sanitizer.title(text);
//             session.setTitle(title.isBlank() ? DEFAULT_TITLE : title);
//         }
//         AiChatSession savedSession = sessions.save(session);

//         AiChatMessage userMessage = newMessage(savedSession.getId(), user, AiChatMessage.SENDER_USER, text,
//                 replyLanguage, now);
//         AiChatMessage assistantMessage = newMessage(savedSession.getId(), user, AiChatMessage.SENDER_ASSISTANT,
//                 reply, replyLanguage, now.plusMillis(1));
//         List<AiChatMessage> saved = messages.saveAll(List.of(userMessage, assistantMessage));
//         AiChatMessage savedAssistant = saved.get(1);

//         return new AiResponse(savedSession.getId(), savedSession.getTitle(), MessageView.of(savedAssistant),
//                 replyLanguage, outcome.needsAdminSupport(), outcome.supportReason(),
//                 List.copyOf(outcome.actions()));
//     }

//     private String runModel(AiPrincipal user, List<Message> conversation, AiToolService.Outcome outcome) {
//         var toolSpecs = tools.specsFor(user.mode());
//         int rounds = properties.getMaxToolRounds();
//         try {
//             for (int round = 0; round <= rounds; round++) {
//                 boolean lastRound = round == rounds;
//                 Completion c = provider.complete(conversation, lastRound ? List.of() : toolSpecs);
//                 if (!c.hasToolCalls()) {
//                     return c.content();
//                 }
//                 List<ToolCall> calls = c.toolCalls().size() > MAX_TOOL_CALLS_PER_ROUND
//                         ? c.toolCalls().subList(0, MAX_TOOL_CALLS_PER_ROUND)
//                         : c.toolCalls();
//                 conversation.add(Message.assistantToolCalls(c.content(), calls));
//                 for (ToolCall call : calls) {
//                     conversation.add(Message.tool(call.id(), tools.execute(user, call, outcome)));
//                 }
//             }
//         } catch (AiProviderException e) {
//             throw mapProviderError(e);
//         }
//         throw unavailable();
//     }

//     private ResponseStatusException mapProviderError(AiProviderException e) {
//         switch (e.kind()) {
//             case NOT_CONFIGURED:
//                 log.error("AI provider is not configured or rejected the key. Check AI_API_KEY / ai.* settings.");
//                 return unavailable();
//             case RATE_LIMITED:
//                 return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
//                         "The assistant is very busy right now. Please try again in a moment.");
//             default:
//                 return unavailable();
//         }
//     }

//     private static ResponseStatusException unavailable() {
//         return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
//                 "The assistant could not answer right now. Please try again in a moment.");
//     }

//     private List<AiChatMessage> recentHistory(AiPrincipal user, String sessionId) {
//         var page = messages.findBySessionIdAndUserIdOrderByCreatedAtDesc(sessionId, user.userId(),
//                 PageRequest.of(0, properties.getMaxContextMessages()));
//         List<AiChatMessage> list = new ArrayList<>(page == null ? List.of() : page.getContent());
//         Collections.reverse(list);
//         return list;
//     }

//     private String languageName(String code) {
//         return languages.supported().stream().filter(l -> code.equals(l.getCode())).map(l -> l.getName()).findFirst()
//                 .orElse("English");
//     }

//     private static AiChatMessage newMessage(String sessionId, AiPrincipal user, String sender, String text,
//             String language, Instant at) {
//         AiChatMessage m = new AiChatMessage();
//         m.setSessionId(sessionId);
//         m.setUserId(user.userId());
//         m.setSender(sender);
//         m.setMessage(text);
//         m.setLanguage(language);
//         m.setMessageType(AiChatMessage.TYPE_TEXT);
//         m.setCreatedAt(at);
//         return m;
//     }

//     public SessionView createSession(AiPrincipal user, CreateSessionRequest request) {
//         return SessionView.of(sessions.save(buildSession(user, request)));
//     }

//     private AiChatSession buildSession(AiPrincipal user, CreateSessionRequest request) {
//         if (sessions.countByUserIdAndStatus(user.userId(), AiChatSession.ACTIVE) >= properties
//                 .getMaxSessionsPerUser()) {
//             throw new ResponseStatusException(HttpStatus.CONFLICT,
//                     "You have too many saved conversations. Please delete some old ones.");
//         }
//         Instant now = Instant.now();
//         AiChatSession s = new AiChatSession();
//         s.setUserId(user.userId());
//         s.setActiveMode(user.mode());
//         s.setPreferredLanguage(languages.normalize(request == null ? null : request.preferredLanguage()));
//         String title = request == null || request.title() == null ? "" : sanitizer.title(request.title());
//         s.setTitle(title.isBlank() ? DEFAULT_TITLE : title);
//         s.setStatus(AiChatSession.ACTIVE);
//         s.setMessageCount(0);
//         s.setCreatedAt(now);
//         s.setUpdatedAt(now);
//         return s;
//     }

//     public PageView<SessionView> listSessions(AiPrincipal user, int page, int size) {
//         return PageView.of(
//                 sessions.findByUserIdAndStatusOrderByUpdatedAtDesc(user.userId(), AiChatSession.ACTIVE,
//                         pageRequest(page, size)),
//                 SessionView::of);
//     }

//     public PageView<MessageView> listMessages(AiPrincipal user, String sessionId, int page, int size) {
//         requireOwned(user, sessionId);
//         return PageView.of(
//                 messages.findBySessionIdAndUserIdOrderByCreatedAtDesc(sessionId, user.userId(),
//                         pageRequest(page, size)),
//                 MessageView::of);
//     }

//     public void deleteSession(AiPrincipal user, String sessionId) {
//         AiChatSession s = requireOwned(user, sessionId);
//         messages.deleteBySessionIdAndUserId(s.getId(), user.userId());
//         sessions.delete(s);
//     }

//     AiChatSession requireOwned(AiPrincipal user, String sessionId) {
//         return sessions.findByIdAndUserId(sessionId, user.userId())
//                 .filter(s -> AiChatSession.ACTIVE.equals(s.getStatus()))
//                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found."));
//     }

//     private PageRequest pageRequest(int page, int size) {
//         int safeSize = Math.min(Math.max(size, 1), properties.getMaxPageSize());
//         return PageRequest.of(Math.max(page, 0), safeSize);
//     }
// }

package com.indocampas.indoestate.ai.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import com.indocampas.indoestate.ai.repository.AiRateLimiter;
import com.indocampas.indoestate.ai.service.AiProviderClient.Completion;
import com.indocampas.indoestate.ai.service.AiProviderClient.Message;
import com.indocampas.indoestate.ai.service.AiProviderClient.ToolCall;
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
import com.indocampas.indoestate.ai.dto.AiRequest;
import com.indocampas.indoestate.ai.dto.AiResponse;
import com.indocampas.indoestate.ai.dto.AiRichContent;

@Service
public class AiChatService {

    static final String DEFAULT_TITLE = "New conversation";
    private static final Logger log = LoggerFactory.getLogger(AiChatService.class);
    private static final int MAX_TOOL_CALLS_PER_ROUND = 4;

    private final AiChatSessionRepository sessions;
    private final AiChatMessageRepository messages;
    private final UserRepository users;
    private final AiLanguageService languages;
    private final AiMessageSanitizer sanitizer;
    private final AiProperties properties;
    private final AiProviderClient provider;
    private final AiPromptService prompts;
    private final AiToolService tools;
    private final AiRateLimiter rateLimiter;

    public AiChatService(AiChatSessionRepository sessions, AiChatMessageRepository messages, UserRepository users,
            AiLanguageService languages, AiMessageSanitizer sanitizer, AiProperties properties,
            AiProviderClient provider, AiPromptService prompts, AiToolService tools, AiRateLimiter rateLimiter) {
        this.sessions = sessions;
        this.messages = messages;
        this.users = users;
        this.languages = languages;
        this.sanitizer = sanitizer;
        this.properties = properties;
        this.provider = provider;
        this.prompts = prompts;
        this.tools = tools;
        this.rateLimiter = rateLimiter;
    }

    public AiPrincipal principal(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        String role = roles == null || roles.isEmpty() ? "" : roles.get(0);
        if (!"BUYER".equals(role) && !"SELLER".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "The assistant is available for Buyer and Seller accounts.");
        }
        String email = jwt.getSubject();
        String userId = jwt.getClaimAsString("userId");
        if (userId == null || userId.isBlank()) {
            userId = users.findByEmail(email).map(User::getId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in again."));
        }
        String name = jwt.getClaimAsString("name");
        return new AiPrincipal(userId, email, role, name == null ? "" : name);
    }

    public AiResponse chat(AiPrincipal user, AiRequest request) {
        String text = sanitizer.clean(request.message());
        if (text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please type a message.");
        }
        rateLimiter.check(user.userId());

        boolean isNew = request.sessionId() == null || request.sessionId().isBlank();
        AiChatSession session = isNew
                ? buildSession(user, new CreateSessionRequest(null, request.preferredLanguage()))
                : requireOwned(user, request.sessionId());

        if (request.preferredLanguage() != null && !request.preferredLanguage().isBlank()) {
            session.setPreferredLanguage(languages.normalize(request.preferredLanguage()));
        }
        String replyLanguage = request.preferredLanguage() != null && !request.preferredLanguage().isBlank()
                ? languages.normalize(request.preferredLanguage())
                : languages.detectReplyLanguage(text, session.getPreferredLanguage());

        List<Message> conversation = new ArrayList<>();
        conversation.add(Message.system(
                prompts.systemPrompt(user, replyLanguage, languageName(replyLanguage))));
        if (!isNew) {
            for (AiChatMessage m : recentHistory(user, session.getId())) {
                conversation.add(AiChatMessage.SENDER_USER.equals(m.getSender()) ? Message.user(m.getMessage())
                        : Message.assistant(m.getMessage()));
            }
        }
        conversation.add(Message.user(text));

        AiToolService.Outcome outcome = new AiToolService.Outcome();
        String reply = sanitizer.reply(runModel(user, conversation, outcome));
        if (reply.isBlank()) {
            throw unavailable();
        }

        Instant now = Instant.now();
        session.setActiveMode(user.mode());
        session.setMessageCount(session.getMessageCount() + 2);
        session.setUpdatedAt(now);
        if (DEFAULT_TITLE.equals(session.getTitle())) {
            String title = sanitizer.title(text);
            session.setTitle(title.isBlank() ? DEFAULT_TITLE : title);
        }
        AiChatSession savedSession = sessions.save(session);

        AiChatMessage userMessage = newMessage(savedSession.getId(), user, AiChatMessage.SENDER_USER, text,
                replyLanguage, now);
        AiChatMessage assistantMessage = newMessage(savedSession.getId(), user, AiChatMessage.SENDER_ASSISTANT,
                reply, replyLanguage, now.plusMillis(1));
        assistantMessage.setRichJson(AiRichContent.write(outcome.cards(), outcome.actions()));
        List<AiChatMessage> saved = messages.saveAll(List.of(userMessage, assistantMessage));
        AiChatMessage savedAssistant = saved.get(1);

        return new AiResponse(savedSession.getId(), savedSession.getTitle(), MessageView.of(savedAssistant),
                replyLanguage, outcome.needsAdminSupport(), outcome.supportReason(),
                List.copyOf(outcome.actions()), List.copyOf(outcome.cards()));
    }

    private String runModel(AiPrincipal user, List<Message> conversation, AiToolService.Outcome outcome) {
        var toolSpecs = tools.specsFor(user.mode());
        int rounds = properties.getMaxToolRounds();
        try {
            for (int round = 0; round <= rounds; round++) {
                boolean lastRound = round == rounds;
                Completion c = provider.complete(conversation, lastRound ? List.of() : toolSpecs);
                if (!c.hasToolCalls()) {
                    return c.content();
                }
                List<ToolCall> calls = c.toolCalls().size() > MAX_TOOL_CALLS_PER_ROUND
                        ? c.toolCalls().subList(0, MAX_TOOL_CALLS_PER_ROUND)
                        : c.toolCalls();
                conversation.add(Message.assistantToolCalls(c.content(), calls));
                for (ToolCall call : calls) {
                    conversation.add(Message.tool(call.id(), tools.execute(user, call, outcome)));
                }
            }
        } catch (AiProviderException e) {
            throw mapProviderError(e);
        }
        throw unavailable();
    }

    private ResponseStatusException mapProviderError(AiProviderException e) {
        switch (e.kind()) {
            case NOT_CONFIGURED:
                log.error("AI provider is not configured or rejected the key. Check AI_API_KEY / ai.* settings.");
                return unavailable();
            case RATE_LIMITED:
                return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "The assistant is very busy right now. Please try again in a moment.");
            default:
                return unavailable();
        }
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "The assistant could not answer right now. Please try again in a moment.");
    }

    private List<AiChatMessage> recentHistory(AiPrincipal user, String sessionId) {
        var page = messages.findBySessionIdAndUserIdOrderByCreatedAtDesc(sessionId, user.userId(),
                PageRequest.of(0, properties.getMaxContextMessages()));
        List<AiChatMessage> list = new ArrayList<>(page == null ? List.of() : page.getContent());
        Collections.reverse(list);
        return list;
    }

    private String languageName(String code) {
        return languages.supported().stream().filter(l -> code.equals(l.getCode())).map(l -> l.getName()).findFirst()
                .orElse("English");
    }

    private static AiChatMessage newMessage(String sessionId, AiPrincipal user, String sender, String text,
            String language, Instant at) {
        AiChatMessage m = new AiChatMessage();
        m.setSessionId(sessionId);
        m.setUserId(user.userId());
        m.setSender(sender);
        m.setMessage(text);
        m.setLanguage(language);
        m.setMessageType(AiChatMessage.TYPE_TEXT);
        m.setCreatedAt(at);
        return m;
    }

    public SessionView createSession(AiPrincipal user, CreateSessionRequest request) {
        return SessionView.of(sessions.save(buildSession(user, request)));
    }

    private AiChatSession buildSession(AiPrincipal user, CreateSessionRequest request) {
        if (sessions.countByUserIdAndStatus(user.userId(), AiChatSession.ACTIVE) >= properties
                .getMaxSessionsPerUser()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You have too many saved conversations. Please delete some old ones.");
        }
        Instant now = Instant.now();
        AiChatSession s = new AiChatSession();
        s.setUserId(user.userId());
        s.setActiveMode(user.mode());
        s.setPreferredLanguage(languages.normalize(request == null ? null : request.preferredLanguage()));
        String title = request == null || request.title() == null ? "" : sanitizer.title(request.title());
        s.setTitle(title.isBlank() ? DEFAULT_TITLE : title);
        s.setStatus(AiChatSession.ACTIVE);
        s.setMessageCount(0);
        s.setCreatedAt(now);
        s.setUpdatedAt(now);
        return s;
    }

    public PageView<SessionView> listSessions(AiPrincipal user, int page, int size) {
        return PageView.of(
                sessions.findByUserIdAndStatusOrderByUpdatedAtDesc(user.userId(), AiChatSession.ACTIVE,
                        pageRequest(page, size)),
                SessionView::of);
    }

    public PageView<MessageView> listMessages(AiPrincipal user, String sessionId, int page, int size) {
        requireOwned(user, sessionId);
        return PageView.of(
                messages.findBySessionIdAndUserIdOrderByCreatedAtDesc(sessionId, user.userId(),
                        pageRequest(page, size)),
                MessageView::of);
    }

    public void deleteSession(AiPrincipal user, String sessionId) {
        AiChatSession s = requireOwned(user, sessionId);
        messages.deleteBySessionIdAndUserId(s.getId(), user.userId());
        sessions.delete(s);
    }

    AiChatSession requireOwned(AiPrincipal user, String sessionId) {
        return sessions.findByIdAndUserId(sessionId, user.userId())
                .filter(s -> AiChatSession.ACTIVE.equals(s.getStatus()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found."));
    }

    private PageRequest pageRequest(int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), properties.getMaxPageSize());
        return PageRequest.of(Math.max(page, 0), safeSize);
    }
}

