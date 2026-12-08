// package com.indocampas.indoestate.notifications;

// import java.util.List;

// import org.springframework.data.mongodb.repository.MongoRepository;

// public interface NotificationRepository extends MongoRepository<Notification, String> {

//     List<Notification> findByUserEmailOrderByCreatedAtDesc(String userEmail);

//     List<Notification> findByAdminTrueOrderByCreatedAtDesc();

//     long countByUserEmailAndReadFalse(String userEmail);

//     long countByAdminTrueAndReadFalse();

//     void deleteByAdminTrue();

//     void deleteByUserEmail(String userEmail);
// }



package com.indocampas.indoestate.notifications;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface NotificationRepository extends MongoRepository<Notification, String> {

    List<Notification> findByUserEmailOrderByCreatedAtDesc(String userEmail);

    List<Notification> findByAdminTrueOrderByCreatedAtDesc();

    long countByUserEmailAndReadFalse(String userEmail);

    List<Notification> findByUserEmailAndRelatedIdAndReadFalse(String userEmail, String relatedId);

    List<Notification> findByAdminTrueAndRelatedIdAndReadFalse(String relatedId);

    long countByAdminTrueAndReadFalse();

    void deleteByAdminTrue();

    void deleteByUserEmail(String userEmail);
}
