package com.indocampas.indoestate.ai.config;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

import com.indocampas.indoestate.ai.model.AiChatMessage;
import com.indocampas.indoestate.ai.model.AiChatSession;

@Component
public class AiIndexInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AiIndexInitializer.class);

    private final MongoTemplate mongo;
    private final AiProperties properties;

    public AiIndexInitializer(MongoTemplate mongo, AiProperties properties) {
        this.mongo = mongo;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        Duration ttl = Duration.ofDays(properties.getRetentionDays());
        try {
            mongo.indexOps(AiChatMessage.class).ensureIndex(
                    new Index().on("createdAt", Sort.Direction.ASC).named("ai_messages_ttl").expire(ttl));
            mongo.indexOps(AiChatSession.class).ensureIndex(
                    new Index().on("updatedAt", Sort.Direction.ASC).named("ai_sessions_ttl").expire(ttl));
        } catch (RuntimeException e) {
            log.warn("Could not create the AI chat retention indexes: {}", e.getMessage());
        }
    }
}
