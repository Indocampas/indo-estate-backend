package com.indocampas.indoestate.ai.repository;

import java.util.Collection;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import com.indocampas.indoestate.ai.model.AiSupportTicket;

public interface AiSupportRepository
                extends MongoRepository<AiSupportTicket, String> {

        long countByUserIdAndStatusIn(
                        String userId,
                        Collection<String> statuses);

        Optional<AiSupportTicket> findByIdAndUserId(
                        String id,
                        String userId);

        Page<AiSupportTicket> findByUserIdOrderByCreatedAtDesc(
                        String userId,
                        Pageable pageable);

        Page<AiSupportTicket> findAllByOrderByCreatedAtDesc(
                        Pageable pageable);

        Page<AiSupportTicket> findByStatusOrderByCreatedAtDesc(
                        String status,
                        Pageable pageable);
}
