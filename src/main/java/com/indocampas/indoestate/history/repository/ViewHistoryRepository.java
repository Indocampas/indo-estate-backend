// package com.indocampas.indoestate.history.repository;

// import java.util.List;
// import java.util.Optional;

// import org.springframework.data.domain.Pageable;
// import org.springframework.data.mongodb.repository.MongoRepository;

// import com.indocampas.indoestate.history.dto.ViewHistory;

// public interface ViewHistoryRepository extends MongoRepository<ViewHistory, String> {

//     Optional<ViewHistory> findByUserEmailAndPropertyId(String userEmail, String propertyId);

//     List<ViewHistory> findByUserEmailOrderByViewedAtDesc(String userEmail, Pageable pageable);

//     List<ViewHistory> findAllByOrderByViewedAtDesc(Pageable pageable);

//     void deleteByUserEmailAndPropertyId(String userEmail, String propertyId);

//     void deleteByUserEmail(String userEmail);

//     void deleteByPropertyId(String propertyId);
// }

package com.indocampas.indoestate.history.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import com.indocampas.indoestate.history.dto.ViewHistory;

public interface ViewHistoryRepository extends MongoRepository<ViewHistory, String> {

    Optional<ViewHistory> findByUserEmailAndPropertyId(String userEmail, String propertyId);

    List<ViewHistory> findByUserEmailOrderByViewedAtDesc(String userEmail, Pageable pageable);

    List<ViewHistory> findAllByOrderByViewedAtDesc(Pageable pageable);

    @Query(value = "{ '$or': [ { 'adminHidden': false }, { 'adminHidden': { '$exists': false } } ] }", sort = "{ 'viewedAt': -1 }")
    List<ViewHistory> findAllVisibleToAdmin(Pageable pageable);

    void deleteByUserEmailAndPropertyId(String userEmail, String propertyId);

    void deleteByUserEmail(String userEmail);

    void deleteByPropertyId(String propertyId);
}
