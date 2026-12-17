package com.screensidekick.core.chat.repository;

import com.screensidekick.core.chat.model.ConversationSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversationSessionRepository extends JpaRepository<ConversationSession, UUID> {

    List<ConversationSession> findByUserIdOrderByLastMessageAtDesc(UUID userId);

    Optional<ConversationSession> findByIdAndUserId(UUID id, UUID userId);
}
