package com.indocampas.indoestate.workflows.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.indocampas.indoestate.workflows.model.WorkflowRecord;

public interface WorkflowRecordRepository
        extends MongoRepository<WorkflowRecord, String> {

    List<WorkflowRecord> findByKindAndUserEmailOrderByCreatedAtDesc(
            String kind,
            String userEmail
    );

    List<WorkflowRecord> findByKindOrderByCreatedAtDesc(String kind);

    java.util.Optional<WorkflowRecord> findFirstByKindAndUserEmailAndPropertyId(String kind, String userEmail, String propertyId);

    long countByKind(String kind);
    

    long countByKindAndStatus(String kind, String status);
    long deleteByKind(String kind);
}
