package com.indocampas.indoestate.savedsearch.model;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "saved_search_alert_deliveries")
@CompoundIndex(name = "saved_search_property_unique", def = "{'savedSearchId': 1, 'propertyId': 1}", unique = true)
public class AlertDelivery {
    @Id
    private String id;
    private String savedSearchId;
    private String propertyId;
    private Instant createdAt = Instant.now();

    public AlertDelivery() {
    }

    public AlertDelivery(String savedSearchId, String propertyId) {
        this.savedSearchId = savedSearchId;
        this.propertyId = propertyId;
    }

    public String getId() {
        return id;
    }

    public String getSavedSearchId() {
        return savedSearchId;
    }

    public String getPropertyId() {
        return propertyId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
