package com.indocampas.indoestate.push;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface DeviceTokenRepository extends MongoRepository<DeviceToken, String> {
    Optional<DeviceToken> findByToken(String token);

    List<DeviceToken> findByUserEmail(String userEmail);

    List<DeviceToken> findByUserEmailIn(Collection<String> userEmails);

    List<DeviceToken> findByRole(String role);

    void deleteByToken(String token);

    void deleteByUserEmailAndToken(String userEmail, String token);
}
