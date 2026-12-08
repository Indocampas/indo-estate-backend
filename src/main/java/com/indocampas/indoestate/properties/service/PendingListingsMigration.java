package com.indocampas.indoestate.properties.service;

import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.indocampas.indoestate.properties.model.Property;
import com.indocampas.indoestate.properties.repository.PropertyRepository;

@Component
public class PendingListingsMigration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PendingListingsMigration.class);

    private final PropertyRepository repository;

    public PendingListingsMigration(PropertyRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<Property> pending = repository.findByStatusInOrderByCreatedAtDesc(List.of("PENDING_VERIFICATION"));
        if (pending.isEmpty()) {
            return;
        }
        for (Property p : pending) {
            p.setStatus("PUBLISHED");
            p.setUpdatedAt(Instant.now());
        }
        repository.saveAll(pending);
        log.info("Published {} listings that were waiting for verification", pending.size());
    }
}
