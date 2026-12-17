package com.screensidekick.core.chat.api;

import com.screensidekick.core.auth.security.AuthenticatedUser;
import com.screensidekick.core.chat.dto.ChatRequest;
import com.screensidekick.core.chat.dto.ChatResponse;
import com.screensidekick.core.chat.dto.ConversationSessionDto;
import com.screensidekick.core.chat.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/chat")
@Tag(name = "AI Chat", description = "Spoiler-safe conversational assistant routed to services/ai")
@SecurityRequirement(name = "bearerAuth")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    @Operation(
            summary = "Send a chat message",
            description = "Loads the user's watchlist spoiler boundaries and forwards the query to the AI service."
    )
    public ChatResponse chat(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody ChatRequest request,
            @RequestHeader(value = "X-Request-ID", required = false) String requestId
    ) {
        String resolvedRequestId = StringUtils.hasText(requestId) ? requestId : UUID.randomUUID().toString();
        return chatService.chat(currentUser.id(), request, resolvedRequestId);
    }

    @GetMapping("/conversations")
    @Operation(summary = "List conversations", description = "Returns the authenticated user's conversation sessions.")
    public List<ConversationSessionDto> listConversations(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return chatService.listConversations(currentUser.id());
    }
}
