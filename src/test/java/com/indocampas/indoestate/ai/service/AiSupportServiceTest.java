package com.indocampas.indoestate.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collection;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.ai.config.AiProperties;
import com.indocampas.indoestate.ai.dto.AdminTicketUpdate;
import com.indocampas.indoestate.ai.dto.SupportRequest;
import com.indocampas.indoestate.ai.dto.TicketView;
import com.indocampas.indoestate.ai.model.AiSupportTicket;
import com.indocampas.indoestate.ai.repository.AiChatMessageRepository;
import com.indocampas.indoestate.ai.repository.AiSupportRepository;
import com.indocampas.indoestate.notifications.NotificationService;

class AiSupportServiceTest {

    private AiSupportRepository tickets;
    private AiChatService chat;
    private NotificationService notifications;
    private AiSupportService service;

    private final AiPrincipal alice = new AiPrincipal("u-alice", "alice@example.com", "BUYER", "Alice");

    @BeforeEach
    void setUp() {
        tickets = mock(AiSupportRepository.class);
        chat = mock(AiChatService.class);
        notifications = mock(NotificationService.class);
        AiProperties props = new AiProperties();
        service = new AiSupportService(tickets, mock(AiChatMessageRepository.class), chat,
                new AiMessageSanitizer(props), props, notifications);
        when(tickets.save(any(AiSupportTicket.class))).thenAnswer(inv -> {
            AiSupportTicket t = inv.getArgument(0);
            t.setId("t-1");
            return t;
        });
    }

    @Test
    void creatingATicketSavesItAsOpenAndNotifiesAdmins() {
        TicketView v = service.create(alice, new SupportRequest(null, "Listing problem", "My plot is stuck", null));
        assertThat(v.status()).isEqualTo(AiSupportTicket.OPEN);
        verify(notifications).toAdmins(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    @SuppressWarnings("unchecked")
    void ticketsAreLimitedPerUser() {
        when(tickets.countByUserIdAndStatusIn(anyString(), any(Collection.class))).thenReturn(5L);
        assertThatThrownBy(() -> service.create(alice, new SupportRequest(null, "A", "B", null)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(tickets, never()).save(any());
    }

    @Test
    void aTicketCannotReferenceSomeoneElsesConversation() {
        when(chat.requireOwned(alice, "s-bob")).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> service.create(alice, new SupportRequest("s-bob", "A", "B", true)))
                .isInstanceOf(ResponseStatusException.class);
        verify(tickets, never()).save(any());
    }

    @Test
    void usersOnlySeeTheirOwnTickets() {
        when(tickets.findByIdAndUserId("t-bob", "u-alice")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getMine(alice, "t-bob")).isInstanceOfSatisfying(
                ResponseStatusException.class, e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void adminCannotSetAnInvalidStatus() {
        AiSupportTicket t = new AiSupportTicket();
        t.setId("t-1");
        when(tickets.findById("t-1")).thenReturn(Optional.of(t));
        assertThatThrownBy(() -> service.adminUpdate("t-1", new AdminTicketUpdate("DONE-ISH", null)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void adminAnswerIsSavedAndTheUserIsNotified() {
        AiSupportTicket t = new AiSupportTicket();
        t.setId("t-1");
        t.setUserEmail("alice@example.com");
        t.setSubject("Listing problem");
        t.setStatus(AiSupportTicket.OPEN);
        when(tickets.findById("t-1")).thenReturn(Optional.of(t));
        var view = service.adminUpdate("t-1", new AdminTicketUpdate("RESOLVED", "Fixed, please check."));
        assertThat(view.status()).isEqualTo("RESOLVED");
        assertThat(view.adminResponse()).isEqualTo("Fixed, please check.");
        verify(notifications).toUser(anyString(), anyString(), anyString(), anyString(), anyString());
    }
}
