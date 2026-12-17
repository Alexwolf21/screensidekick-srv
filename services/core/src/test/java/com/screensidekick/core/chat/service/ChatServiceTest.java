package com.screensidekick.core.chat.service;

import com.screensidekick.core.catalog.model.MediaType;
import com.screensidekick.core.chat.client.AiServiceClient;
import com.screensidekick.core.chat.dto.AgentChatRequest;
import com.screensidekick.core.chat.dto.AgentChatResponse;
import com.screensidekick.core.chat.dto.ChatRequest;
import com.screensidekick.core.chat.dto.ReferencedTitleDto;
import com.screensidekick.core.chat.model.ConversationSession;
import com.screensidekick.core.chat.repository.ConversationSessionRepository;
import com.screensidekick.core.user.model.User;
import com.screensidekick.core.user.repository.UserRepository;
import com.screensidekick.core.watchlist.dto.SpoilerBoundaryDto;
import com.screensidekick.core.watchlist.model.WatchStatus;
import com.screensidekick.core.watchlist.service.WatchlistService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private ConversationSessionRepository sessionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private WatchlistService watchlistService;

    @Mock
    private AiServiceClient aiServiceClient;

    @InjectMocks
    private ChatService chatService;

    @Test
    void chatCreatesSessionAndForwardsSpoilerBoundariesToAiService() {
        UUID userId = UUID.randomUUID();
        var user = new User(userId, "alice@example.com", "alice", "hash");
        var boundary = new SpoilerBoundaryDto(
                UUID.randomUUID(), 60059, MediaType.TV, "Better Call Saul",
                WatchStatus.WATCHING, 2, 3, false
        );

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(sessionRepository.save(any(ConversationSession.class))).thenAnswer(inv -> inv.getArgument(0));
        when(watchlistService.getSpoilerBoundaries(userId)).thenReturn(List.of(boundary));
        when(aiServiceClient.chat(any(AgentChatRequest.class), eq("req-1"))).thenAnswer(inv -> {
            AgentChatRequest req = inv.getArgument(0);
            return new AgentChatResponse(
                    req.conversationId(),
                    "Consider Ozark or Breaking Bad.",
                    "RECOMMENDATION",
                    List.of(new ReferencedTitleDto(1396, MediaType.TV, "Breaking Bad", new BigDecimal("8.90"))),
                    false,
                    List.of()
            );
        });

        var response = chatService.chat(userId, new ChatRequest(null, "Recommend shows like Better Call Saul"), "req-1");

        assertThat(response.answer()).isEqualTo("Consider Ozark or Breaking Bad.");
        assertThat(response.intent()).isEqualTo("RECOMMENDATION");

        var captor = ArgumentCaptor.forClass(AgentChatRequest.class);
        verify(aiServiceClient).chat(captor.capture(), eq("req-1"));
        assertThat(captor.getValue().spoilerBoundaries()).hasSize(1);
        assertThat(captor.getValue().spoilerBoundaries().get(0).maxSeason()).isEqualTo(2);
    }
}
