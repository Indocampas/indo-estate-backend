// package com.indocampas.indoestate.properties.model;

// import java.time.Instant;
// import java.util.ArrayList;
// import java.util.List;
// import org.springframework.data.annotation.Id;
// import org.springframework.data.annotation.Transient;
// import com.fasterxml.jackson.annotation.JsonIgnore;
// import org.springframework.data.mongodb.core.index.Indexed;
// import org.springframework.data.mongodb.core.mapping.Document;

// @Document(collection = "properties")
// public class Property {
//     @Id
//     private String id;
//     private String title;
//     private String category;
//     private String description;
//     private String locality;
//     private double areaSqFt;
//     private long askingPrice;
//     private Double latitude;
//     private Double longitude;
//     private List<String> imageUrls = new ArrayList<>();
//     private String status;
//     @Indexed
//     private String sellerEmail;
//     private String sellerName;
//     private String adminRemarks;
//     private long views;
//     private Instant createdAt;
//     private Instant updatedAt;

//     @Transient
//     private Long marketPrice;
//     @Transient
//     private Long marketRatePerSqFt;
//     @Transient
//     private Long marketRangeLow;
//     @Transient
//     private Long marketRangeHigh;
//     @Transient
//     private Integer marketComparables;
//     @Transient
//     private String marketConfidence;

//     public record BoundaryPoint(double latitude, double longitude) {
//     }

//     private List<BoundaryPoint> boundaryPoints = new ArrayList<>();

//     public List<BoundaryPoint> getBoundaryPoints() {
//         return boundaryPoints;
//     }

//     public void setBoundaryPoints(List<BoundaryPoint> points) {
//         boundaryPoints = points == null
//                 ? new ArrayList<>()
//                 : new ArrayList<>(points);
//     }

//     public String getId() {
//         return id;
//     }

//     public void setId(String v) {
//         id = v;
//     }

//     public String getTitle() {
//         return title;
//     }

//     public void setTitle(String v) {
//         title = v;
//     }

//     public String getCategory() {
//         return category;
//     }

//     public void setCategory(String v) {
//         category = v;
//     }

//     public String getDescription() {
//         return description;
//     }

//     public void setDescription(String v) {
//         description = v;
//     }

//     public String getLocality() {
//         return locality;
//     }

//     public void setLocality(String v) {
//         locality = v;
//     }

//     public double getAreaSqFt() {
//         return areaSqFt;
//     }

//     public void setAreaSqFt(double v) {
//         areaSqFt = v;
//     }

//     public long getAskingPrice() {
//         return askingPrice;
//     }

//     public void setAskingPrice(long v) {
//         askingPrice = v;
//     }

//     public Double getLatitude() {
//         return latitude;
//     }

//     public void setLatitude(Double v) {
//         latitude = v;
//     }

//     public Double getLongitude() {
//         return longitude;
//     }

//     public void setLongitude(Double v) {
//         longitude = v;
//     }

//     public List<String> getImageUrls() {
//         return imageUrls;
//     }

//     public void setImageUrls(List<String> v) {
//         imageUrls = v == null ? new ArrayList<>() : v;
//     }

//     public String getStatus() {
//         return status;
//     }

//     public void setStatus(String v) {
//         status = v;
//     }

//     @JsonIgnore
//     public String getSellerEmail() {
//         return sellerEmail;
//     }

//     public void setSellerEmail(String v) {
//         sellerEmail = v;
//     }

//     public String getAdminRemarks() {
//         return adminRemarks;
//     }

//     public void setAdminRemarks(String v) {
//         adminRemarks = v;
//     }

//     public long getViews() {
//         return views;
//     }

//     public void setViews(long v) {
//         views = v;
//     }

//     public String getSellerName() {
//         return sellerName;
//     }

//     public void setSellerName(String v) {
//         sellerName = v;
//     }

//     public Instant getCreatedAt() {
//         return createdAt;
//     }

//     public void setCreatedAt(Instant v) {
//         createdAt = v;
//     }

//     public Instant getUpdatedAt() {
//         return updatedAt;
//     }

//     public void setUpdatedAt(Instant v) {
//         updatedAt = v;
//     }

//     public Long getMarketPrice() {
//         return marketPrice;
//     }

//     public void setMarketPrice(Long v) {
//         marketPrice = v;
//     }

//     public Long getMarketRatePerSqFt() {
//         return marketRatePerSqFt;
//     }

//     public void setMarketRatePerSqFt(Long v) {
//         marketRatePerSqFt = v;
//     }

//     public Long getMarketRangeLow() {
//         return marketRangeLow;
//     }

//     public void setMarketRangeLow(Long v) {
//         marketRangeLow = v;
//     }

//     public Long getMarketRangeHigh() {
//         return marketRangeHigh;
//     }

//     public void setMarketRangeHigh(Long v) {
//         marketRangeHigh = v;
//     }

//     public Integer getMarketComparables() {
//         return marketComparables;
//     }

//     public void setMarketComparables(Integer v) {
//         marketComparables = v;
//     }

//     public String getMarketConfidence() {
//         return marketConfidence;
//     }

//     public void setMarketConfidence(String v) {
//         marketConfidence = v;
//     }
// }
package com.indocampas.indoestate.properties.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "properties")
public class Property {
    @Id
    private String id;
    private String title;
    private String category;
    private String listingType = "SALE";
    private String description;
    private String locality;
    private double areaSqFt;
    private long askingPrice;
    private Double latitude;
    private Double longitude;
    private List<String> imageUrls = new ArrayList<>();
    private String status;
    @Indexed
    private String sellerEmail;
    private String sellerName;
    private String adminRemarks;
    private long views;
    private Instant createdAt;
    private Instant updatedAt;

    @Transient
    private Long marketPrice;
    @Transient
    private Long marketRatePerSqFt;
    @Transient
    private Long marketRangeLow;
    @Transient
    private Long marketRangeHigh;
    @Transient
    private Integer marketComparables;
    @Transient
    private String marketConfidence;

    public record BoundaryPoint(double latitude, double longitude) {
    }

    private List<BoundaryPoint> boundaryPoints = new ArrayList<>();

    public List<BoundaryPoint> getBoundaryPoints() {
        return boundaryPoints;
    }

    public void setBoundaryPoints(List<BoundaryPoint> points) {
        boundaryPoints = points == null
                ? new ArrayList<>()
                : new ArrayList<>(points);
    }

    public String getId() {
        return id;
    }

    public void setId(String v) {
        id = v;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String v) {
        title = v;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String v) {
        category = v;
    }

    public String getListingType() {
        return listingType == null || listingType.isBlank() ? "SALE" : listingType;
    }

    public void setListingType(String v) {
        listingType = "RENT".equalsIgnoreCase(v) ? "RENT" : "SALE";
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String v) {
        description = v;
    }

    public String getLocality() {
        return locality;
    }

    public void setLocality(String v) {
        locality = v;
    }

    public double getAreaSqFt() {
        return areaSqFt;
    }

    public void setAreaSqFt(double v) {
        areaSqFt = v;
    }

    public long getAskingPrice() {
        return askingPrice;
    }

    public void setAskingPrice(long v) {
        askingPrice = v;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double v) {
        latitude = v;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double v) {
        longitude = v;
    }

    public List<String> getImageUrls() {
        return imageUrls;
    }

    public void setImageUrls(List<String> v) {
        imageUrls = v == null ? new ArrayList<>() : v;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String v) {
        status = v;
    }

    @JsonIgnore
    public String getSellerEmail() {
        return sellerEmail;
    }

    public void setSellerEmail(String v) {
        sellerEmail = v;
    }

    public String getAdminRemarks() {
        return adminRemarks;
    }

    public void setAdminRemarks(String v) {
        adminRemarks = v;
    }

    public long getViews() {
        return views;
    }

    public void setViews(long v) {
        views = v;
    }

    public String getSellerName() {
        return sellerName;
    }

    public void setSellerName(String v) {
        sellerName = v;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant v) {
        createdAt = v;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant v) {
        updatedAt = v;
    }

    public Long getMarketPrice() {
        return marketPrice;
    }

    public void setMarketPrice(Long v) {
        marketPrice = v;
    }

    public Long getMarketRatePerSqFt() {
        return marketRatePerSqFt;
    }

    public void setMarketRatePerSqFt(Long v) {
        marketRatePerSqFt = v;
    }

    public Long getMarketRangeLow() {
        return marketRangeLow;
    }

    public void setMarketRangeLow(Long v) {
        marketRangeLow = v;
    }

    public Long getMarketRangeHigh() {
        return marketRangeHigh;
    }

    public void setMarketRangeHigh(Long v) {
        marketRangeHigh = v;
    }

    public Integer getMarketComparables() {
        return marketComparables;
    }

    public void setMarketComparables(Integer v) {
        marketComparables = v;
    }

    public String getMarketConfidence() {
        return marketConfidence;
    }

    public void setMarketConfidence(String v) {
        marketConfidence = v;
    }
}
