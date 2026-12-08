package com.indocampas.indoestate.ai.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import com.indocampas.indoestate.ai.model.AiChatSession;

public interface AiChatSessionRepository extends MongoRepository<AiChatSession, String> {

    Page<AiChatSession> findByUserIdAndStatusOrderByUpdatedAtDesc(String userId, String status, Pageable pageable);

    Optional<AiChatSession> findByIdAndUserId(String id, String userId);

    long countByUserIdAndStatus(String userId, String status);
}
