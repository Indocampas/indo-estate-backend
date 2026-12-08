package com.indocampas.indoestate.savedsearch.repository;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

import com.indocampas.indoestate.savedsearch.model.SavedSearch;

public interface SavedSearchRepository extends MongoRepository<SavedSearch, String> {
    List<SavedSearch> findByUserEmailOrderByUpdatedAtDesc(String userEmail);

    List<SavedSearch> findByAlertsEnabledTrueAndListingTypeIgnoreCase(String listingType);
}
