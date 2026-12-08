package com.indocampas.indoestate.savedsearch.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "saved_searches")
public class SavedSearch {
    @Id
    private String id;
    @Indexed
    private String userEmail;
    private String name;
    private String listingType = "SALE";
    private String locality;
    private String category;
    private Long minPrice;
    private Long maxPrice;
    private Double minAreaSqFt;
    private Double maxAreaSqFt;
    private boolean alertsEnabled = true;
    private List<String> notifiedPropertyIds = new ArrayList<>();
    private Instant createdAt;
    private Instant updatedAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getListingType() {
        return listingType;
    }

    public void setListingType(String value) {
        this.listingType = "RENT".equalsIgnoreCase(value) ? "RENT" : "SALE";
    }

    public String getLocality() {
        return locality;
    }

    public void setLocality(String locality) {
        this.locality = locality;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Long getMinPrice() {
        return minPrice;
    }

    public void setMinPrice(Long minPrice) {
        this.minPrice = minPrice;
    }

    public Long getMaxPrice() {
        return maxPrice;
    }

    public void setMaxPrice(Long maxPrice) {
        this.maxPrice = maxPrice;
    }

    public Double getMinAreaSqFt() {
        return minAreaSqFt;
    }

    public void setMinAreaSqFt(Double minAreaSqFt) {
        this.minAreaSqFt = minAreaSqFt;
    }

    public Double getMaxAreaSqFt() {
        return maxAreaSqFt;
    }

    public void setMaxAreaSqFt(Double maxAreaSqFt) {
        this.maxAreaSqFt = maxAreaSqFt;
    }

    public boolean isAlertsEnabled() {
        return alertsEnabled;
    }

    public void setAlertsEnabled(boolean alertsEnabled) {
        this.alertsEnabled = alertsEnabled;
    }

    public List<String> getNotifiedPropertyIds() {
        return notifiedPropertyIds;
    }

    public void setNotifiedPropertyIds(List<String> ids) {
        this.notifiedPropertyIds = ids == null ? new ArrayList<>() : ids;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
