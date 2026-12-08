package com.indocampas.indoestate.savedsearch.service;

import java.util.Locale;
import org.springframework.context.event.EventListener;
import jakarta.annotation.PostConstruct;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import com.indocampas.indoestate.properties.model.Property;
import com.indocampas.indoestate.push.PushService;
import com.indocampas.indoestate.savedsearch.model.AlertDelivery;
import com.indocampas.indoestate.savedsearch.model.SavedSearch;
import com.indocampas.indoestate.savedsearch.repository.AlertDeliveryRepository;
import com.indocampas.indoestate.savedsearch.repository.SavedSearchRepository;
import org.bson.Document;
import com.mongodb.client.MongoCollection;
import java.util.List;

@Component
public class SavedSearchAlertListener {
    public record PropertyPublished(Property property) {
    }

    private final SavedSearchRepository searches;
    private final AlertDeliveryRepository deliveries;
    private final PushService push;
    private final MongoTemplate mongo;

    public SavedSearchAlertListener(SavedSearchRepository searches, AlertDeliveryRepository deliveries,
            PushService push, MongoTemplate mongo) {
        this.searches = searches;
        this.deliveries = deliveries;
        this.push = push;
        this.mongo = mongo;
    }

    @PostConstruct
    void ensureDeduplicationIndex() {

        MongoCollection<Document> collection = mongo.getCollection(
                mongo.getCollectionName(AlertDelivery.class));

        Document expectedKeys = new Document("savedSearchId", 1)
                .append("propertyId", 1);

        List<Document> existingIndexes = collection.listIndexes()
                .into(new java.util.ArrayList<>());

        for (Document index : existingIndexes) {

            Document keys = (Document) index.get("key");

            if (expectedKeys.equals(keys)) {

                boolean unique = Boolean.TRUE.equals(index.getBoolean("unique"));

                boolean sparse = Boolean.TRUE.equals(index.getBoolean("sparse"));

                boolean partial = index.containsKey("partialFilterExpression");

                if (unique && !sparse && !partial) {

                    return;
                }

                throw new IllegalStateException(
                        "An index already exists for savedSearchId + propertyId, "
                                + "but it is not the required unique index. "
                                + "Inspect the MongoDB index before migrating it.");
            }
        }

        mongo.indexOps(AlertDelivery.class).ensureIndex(
                new Index()
                        .on("savedSearchId", Sort.Direction.ASC)
                        .on("propertyId", Sort.Direction.ASC)
                        .unique()
                        .named("saved_search_property_unique"));
    }

    @EventListener
    public void onPublished(PropertyPublished event) {
        Property p = event.property();
        if (p == null || p.getId() == null || !("PUBLISHED".equals(p.getStatus()) || "VERIFIED".equals(p.getStatus())))
            return;
        if (!push.isEnabled())
            return;
        for (SavedSearch s : searches.findByAlertsEnabledTrueAndListingTypeIgnoreCase(p.getListingType())) {
            if (s.getUserEmail() == null || s.getUserEmail().equalsIgnoreCase(p.getSellerEmail()) || !matches(s, p))
                continue;
            try {
                deliveries.save(new AlertDelivery(s.getId(), p.getId()));
            } catch (DuplicateKeyException duplicate) {
                continue;
            }
            String place = p.getLocality() == null ? "your saved search" : p.getLocality();
            push.sendToUser(s.getUserEmail(), "New property matching your search",
                    p.getTitle() + " is now available in " + place,
                    java.util.Map.of("type", "SAVED_SEARCH_MATCH", "propertyId", p.getId(), "savedSearchId",
                            s.getId()));
        }
    }

    private static boolean matches(SavedSearch s, Property p) {
        if (!same(s.getListingType(), p.getListingType()))
            return false;
        if (s.getLocality() != null && (p.getLocality() == null
                || !p.getLocality().toLowerCase(Locale.ROOT).contains(s.getLocality().toLowerCase(Locale.ROOT))))
            return false;
        if (s.getCategory() != null && !same(s.getCategory(), p.getCategory()))
            return false;
        if (s.getMinPrice() != null && p.getAskingPrice() < s.getMinPrice())
            return false;
        if (s.getMaxPrice() != null && p.getAskingPrice() > s.getMaxPrice())
            return false;
        if (s.getMinAreaSqFt() != null && p.getAreaSqFt() < s.getMinAreaSqFt())
            return false;
        if (s.getMaxAreaSqFt() != null && p.getAreaSqFt() > s.getMaxAreaSqFt())
            return false;
        return true;
    }

    private static boolean same(String a, String b) {
        return a != null && b != null && a.equalsIgnoreCase(b);
    }
}
