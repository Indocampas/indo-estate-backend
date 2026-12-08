package com.indocampas.indoestate.contact.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.indocampas.indoestate.contact.dto.ContactMessage;

public interface ContactMessageRepository extends MongoRepository<ContactMessage, String> {

    List<ContactMessage> findAllByOrderByCreatedAtDesc();

    List<ContactMessage> findByUserEmailOrderByCreatedAtDesc(String userEmail);

    long countByStatus(String status);
}
