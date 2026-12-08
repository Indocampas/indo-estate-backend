package com.indocampas.indoestate.users.repository;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.indocampas.indoestate.users.model.PendingRegistration;

public interface PendingRegistrationRepository
        extends MongoRepository<PendingRegistration, String> {
}
