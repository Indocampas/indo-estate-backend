package com.indocampas.indoestate.ai.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import com.indocampas.indoestate.ai.model.AiChatMessage;

public interface AiChatMessageRepository extends MongoRepository<AiChatMessage, String> {

    Page<AiChatMessage> findBySessionIdAndUserIdOrderByCreatedAtDesc(String sessionId, String userId,
            Pageable pageable);

    long deleteBySessionIdAndUserId(String sessionId, String userId);
}
