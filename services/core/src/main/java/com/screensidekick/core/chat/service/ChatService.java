package com.screensidekick.core.chat.service;

import com.screensidekick.core.chat.client.AiServiceClient;
import com.screensidekick.core.chat.dto.AgentChatRequest;
import com.screensidekick.core.chat.dto.AgentChatResponse;
import com.screensidekick.core.chat.dto.ChatRequest;
import com.screensidekick.core.chat.dto.ChatResponse;
import com.screensidekick.core.chat.dto.ConversationSessionDto;
import com.screensidekick.core.chat.model.ConversationSession;
import com.screensidekick.core.chat.repository.ConversationSessionRepository;
import com.screensidekick.core.common.exception.ResourceNotFoundException;
import com.screensidekick.core.user.model.User;
import com.screensidekick.core.user.repository.UserRepository;
import com.screensidekick.core.watchlist.service.WatchlistService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ChatService {

    private final ConversationSessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final WatchlistService watchlistService;
    private final AiServiceClient aiServiceClient;

    public ChatService(
            ConversationSessionRepository sessionRepository,
            UserRepository userRepository,
            WatchlistService watchlistService,
            AiServiceClient aiServiceClient
    ) {
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
        this.watchlistService = watchlistService;
        this.aiServiceClient = aiServiceClient;
    }

    @Transactional
    public ChatResponse chat(UUID userId, ChatRequest request, String requestId) {
        ConversationSession session = resolveSession(userId, request);
        var boundaries = watchlistService.getSpoilerBoundaries(userId).stream()
                .map(AgentChatRequest.SpoilerBoundaryPayload::from)
                .toList();

        var agentRequest = new AgentChatRequest(
                userId,
                session.getId(),
                request.query().trim(),
                boundaries
        );

        AgentChatResponse agentResponse = aiServiceClient.chat(agentRequest, requestId);
        session.setLastMessageAt(Instant.now());
        sessionRepository.save(session);

        return new ChatResponse(
                session.getId(),
                agentResponse.answer(),
                agentResponse.intent(),
                agentResponse.referencedTitles() != null ? agentResponse.referencedTitles() : List.of(),
                agentResponse.spoilerFiltered(),
                agentResponse.warnings() != null ? agentResponse.warnings() : List.of()
        );
    }

    @Transactional(readOnly = true)
    public List<ConversationSessionDto> listConversations(UUID userId) {
        return sessionRepository.findByUserIdOrderByLastMessageAtDesc(userId).stream()
                .map(s -> new ConversationSessionDto(s.getId(), s.getTitle(), s.getCreatedAt(), s.getLastMessageAt()))
                .toList();
    }

    private ConversationSession resolveSession(UUID userId, ChatRequest request) {
        if (request.conversationId() != null) {
            return sessionRepository.findByIdAndUserId(request.conversationId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Conversation session not found"));
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        String title = request.query().trim();
        if (title.length() > 80) {
            title = title.substring(0, 77) + "...";
        }
        return sessionRepository.save(new ConversationSession(UUID.randomUUID(), user, title));
    }
}
