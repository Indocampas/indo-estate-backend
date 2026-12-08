// package com.indocampas.indoestate.advertisements.model;

// import java.time.Instant;

// import org.springframework.data.annotation.Id;
// import org.springframework.data.mongodb.core.index.CompoundIndex;
// import org.springframework.data.mongodb.core.mapping.Document;

// @Document(collection = "advertisements")
// @CompoundIndex(name = "active_audience_created", def = "{'active': 1, 'targetAudience': 1, 'createdAt': -1}")
// public class Advertisement {
//     @Id
//     private String id;
//     private String title;
//     private String description;
//     private String mediaUrl;
//     private String mediaType;
//     private String imageUrl;
//     private String targetUrl;
//     private String targetAudience;
//     private boolean active;
//     private Instant createdAt;
//     private Instant updatedAt;

//     public String getId() {
//         return id;
//     }

//     public void setId(String id) {
//         this.id = id;
//     }

//     public String getTitle() {
//         return title;
//     }

//     public void setTitle(String title) {
//         this.title = title;
//     }

//     public String getDescription() {
//         return description;
//     }

//     public void setDescription(String description) {
//         this.description = description;
//     }

//     public String getMediaUrl() {
//         return mediaUrl;
//     }

//     public void setMediaUrl(String mediaUrl) {
//         this.mediaUrl = mediaUrl;
//     }

//     public String getMediaType() {
//         return mediaType;
//     }

//     public void setMediaType(String mediaType) {
//         this.mediaType = mediaType;
//     }

//     public String getImageUrl() {
//         return imageUrl;
//     }

//     public void setImageUrl(String imageUrl) {
//         this.imageUrl = imageUrl;
//     }

//     public String getTargetUrl() {
//         return targetUrl;
//     }

//     public void setTargetUrl(String targetUrl) {
//         this.targetUrl = targetUrl;
//     }

//     public String getTargetAudience() {
//         return targetAudience;
//     }

//     public void setTargetAudience(String targetAudience) {
//         this.targetAudience = targetAudience;
//     }

//     public boolean isActive() {
//         return active;
//     }

//     public void setActive(boolean active) {
//         this.active = active;
//     }

//     public Instant getCreatedAt() {
//         return createdAt;
//     }

//     public void setCreatedAt(Instant createdAt) {
//         this.createdAt = createdAt;
//     }

//     public Instant getUpdatedAt() {
//         return updatedAt;
//     }

//     public void setUpdatedAt(Instant updatedAt) {
//         this.updatedAt = updatedAt;
//     }
// }



package com.indocampas.indoestate.advertisements.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "advertisements")
@CompoundIndex(name = "active_audience_created", def = "{'active': 1, 'targetAudience': 1, 'createdAt': -1}")
public class Advertisement {
    @Id
    private String id;
    private String title;
    private String description;
    private String mediaUrl;
    private String mediaType;
    private String imageUrl;
    private String targetUrl;
    private String targetAudience;
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;
    /** Schedule window. null = no limit on that side. */
    private Instant startAt;
    private Instant endAt;
    /** Location targeting. All null = common ad shown to every user. */
    private String locationName;
    private Double latitude;
    private Double longitude;
    private Double radiusKm;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getMediaUrl() {
        return mediaUrl;
    }

    public void setMediaUrl(String mediaUrl) {
        this.mediaUrl = mediaUrl;
    }

    public String getMediaType() {
        return mediaType;
    }

    public void setMediaType(String mediaType) {
        this.mediaType = mediaType;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getTargetUrl() {
        return targetUrl;
    }

    public void setTargetUrl(String targetUrl) {
        this.targetUrl = targetUrl;
    }

    public String getTargetAudience() {
        return targetAudience;
    }

    public void setTargetAudience(String targetAudience) {
        this.targetAudience = targetAudience;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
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

    public Instant getStartAt() { return startAt; }
    public void setStartAt(Instant startAt) { this.startAt = startAt; }
    public Instant getEndAt() { return endAt; }
    public void setEndAt(Instant endAt) { this.endAt = endAt; }
    public String getLocationName() { return locationName; }
    public void setLocationName(String locationName) { this.locationName = locationName; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public Double getRadiusKm() { return radiusKm; }
    public void setRadiusKm(Double radiusKm) { this.radiusKm = radiusKm; }

    public boolean hasLocation() {
        return latitude != null && longitude != null;
    }
}
