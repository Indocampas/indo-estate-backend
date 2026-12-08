// package com.indocampas.indoestate.properties.controller;

// import java.time.Instant;
// import java.util.List;
// import java.util.Locale;

// import org.springframework.http.HttpStatus;
// import org.springframework.security.oauth2.jwt.Jwt;
// import org.springframework.security.core.annotation.AuthenticationPrincipal;
// import org.springframework.web.bind.annotation.*;
// import org.springframework.web.server.ResponseStatusException;

// import com.indocampas.indoestate.favourites.FavouriteRepository;
// import com.indocampas.indoestate.notifications.NotificationService;
// import com.indocampas.indoestate.properties.dto.PropertyRequest;
// import com.indocampas.indoestate.properties.model.Property;
// import com.indocampas.indoestate.properties.repository.PropertyRepository;
// import com.indocampas.indoestate.properties.service.MarketPriceService;

// import jakarta.validation.Valid;

// @RestController
// @RequestMapping("/api/v1")
// public class PropertyController {
//     private final PropertyRepository repository;

//     private final NotificationService notifications;
//     private final FavouriteRepository favourites;
//     private final MarketPriceService market;

//     public PropertyController(PropertyRepository repository, NotificationService notifications,
//             FavouriteRepository favourites, MarketPriceService market) {
//         this.repository = repository;
//         this.notifications = notifications;
//         this.favourites = favourites;
//         this.market = market;
//     }

//     public record PublicProperty(
//             String id,
//             String title,
//             String category,
//             String listingType,
//             String description,
//             String locality,
//             double areaSqFt,
//             long askingPrice,
//             Double latitude,
//             Double longitude,
//             List<String> imageUrls,
//             String status,
//             long views,
//             Instant createdAt,
//             List<Property.BoundaryPoint> boundaryPoints,
//             Long marketPrice,
//             Long marketRatePerSqFt,
//             Long marketRangeLow,
//             Long marketRangeHigh,
//             Integer marketComparables,
//             String marketConfidence) {

//         static PublicProperty of(Property p, MarketPriceService.Estimate e) {
//             return new PublicProperty(
//                     p.getId(),
//                     p.getTitle(),
//                     p.getCategory(),
//                     p.getListingType(),
//                     p.getDescription(),
//                     p.getLocality(),
//                     p.getAreaSqFt(),
//                     p.getAskingPrice(),
//                     p.getLatitude(),
//                     p.getLongitude(),
//                     p.getImageUrls(),
//                     p.getStatus(),
//                     p.getViews(),
//                     p.getCreatedAt(),
//                     p.getBoundaryPoints(),
//                     e == null ? null : e.marketPrice(),
//                     e == null ? null : e.ratePerSqFt(),
//                     e == null ? null : e.rangeLow(),
//                     e == null ? null : e.rangeHigh(),
//                     e == null ? null : e.comparables(),
//                     e == null ? null : e.confidence());
//         }
//     }

//     private static final List<String> LIVE = List.of("PUBLISHED", "VERIFIED");

//     @GetMapping("/properties")
//     public List<PublicProperty> publicProperties(@RequestParam(required = false) String listingType) {
//         List<Property> live = market.livePool();
//         return live.stream()
//                 .filter(p -> listingType == null || listingType.isBlank()
//                         || p.getListingType().equalsIgnoreCase(listingType))
//                 .map(p -> PublicProperty.of(p, market.estimate(p, live))).toList();
//     }

//     @GetMapping("/properties/nearby")
//     public List<PublicProperty> nearby(@RequestParam double latitude, @RequestParam double longitude,
//             @RequestParam(defaultValue = "25") double radiusKm) {
//         if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180)
//             throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid coordinates");
//         double radius = Math.min(Math.max(radiusKm, 1), 500);
//         List<Property> live = market.livePool();
//         return live.stream()
//                 .filter(p -> p.getLatitude() != null && p.getLongitude() != null)
//                 .filter(p -> distanceKm(latitude, longitude, p.getLatitude(), p.getLongitude()) <= radius)
//                 .map(p -> PublicProperty.of(p, market.estimate(p, live))).toList();
//     }

//     @GetMapping("/properties/{id}")
//     public PublicProperty publicProperty(@PathVariable String id) {
//         Property p = repository.findById(id)
//                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
//         if (!LIVE.contains(p.getStatus()))
//             throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found");
//         p.setViews(p.getViews() + 1);
//         repository.save(p);
//         return PublicProperty.of(p, market.estimate(p, market.livePool()));
//     }

//     private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
//         double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
//         double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
//                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
//                         * Math.sin(dLon / 2) * Math.sin(dLon / 2);
//         return 6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
//     }

//     @GetMapping("/properties/mine")
//     public List<Property> myProperties(@AuthenticationPrincipal Jwt jwt) {
//         List<Property> mine = repository.findBySellerEmailOrderByCreatedAtDesc(jwt.getSubject());
//         market.attachAll(mine, market.livePool());
//         return mine;
//     }

//     @PostMapping("/properties")
//     @ResponseStatus(HttpStatus.CREATED)
//     public Property create(@Valid @RequestBody PropertyRequest request, @AuthenticationPrincipal Jwt jwt) {
//         Property p = new Property();
//         apply(p, request);
//         p.setSellerEmail(jwt.getSubject());
//         p.setSellerName(jwt.getClaimAsString("name"));
//         p.setStatus("PUBLISHED");
//         p.setCreatedAt(Instant.now());
//         p.setUpdatedAt(Instant.now());
//         Property saved = repository.save(p);
//         String kind = "RENT".equals(saved.getListingType()) ? "for rent" : "for sale";
//         notifications.toAdmins("PROPERTY", "New property listed",
//                 saved.getSellerName() + " listed \"" + saved.getTitle() + "\" " + kind + ".", saved.getId());
//         notifications.toUser(jwt.getSubject(), "PROPERTY", "Property published",
//                 "\"" + saved.getTitle() + "\" is live and visible to buyers.", saved.getId());
//         announceIfNewlyPublic(null, saved);
//         return saved;
//     }

//     @PutMapping("/properties/{id}")
//     public Property update(@PathVariable String id, @Valid @RequestBody PropertyRequest request,
//             @AuthenticationPrincipal Jwt jwt) {
//         Property p = ownedOrAdmin(id, jwt);
//         List<String> roles = jwt.getClaimAsStringList("roles");
//         boolean admin = roles != null && roles.contains("ADMIN");
//         String before = p.getStatus();
//         if (!admin && ("PENDING_VERIFICATION".equals(before) || "NEEDS_INFORMATION".equals(before)
//                 || "REJECTED".equals(before))) {
//             p.setStatus("PUBLISHED");
//             p.setAdminRemarks(null);
//         }
//         apply(p, request);
//         p.setUpdatedAt(Instant.now());
//         Property saved = repository.save(p);
//         announceIfNewlyPublic(before, saved);
//         return saved;
//     }

//     @DeleteMapping("/properties/{id}")
//     @ResponseStatus(HttpStatus.NO_CONTENT)
//     public void delete(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
//         Property p = ownedOrAdmin(id, jwt);
//         favourites.deleteByPropertyId(p.getId());
//         repository.delete(p);
//     }

//     @GetMapping("/admin/properties")
//     public List<Property> allForAdmin() {
//         List<Property> all = repository.findAll();
//         List<Property> live = all.stream().filter(MarketPriceService::isLive).toList();
//         market.attachAll(all, live);
//         return all;
//     }

//     private static final List<String> STATUSES = List.of("PENDING_VERIFICATION", "VERIFIED", "PUBLISHED", "REJECTED",
//             "NEEDS_INFORMATION");

//     @PostMapping("/admin/properties")
//     @ResponseStatus(HttpStatus.CREATED)
//     public Property adminCreate(@Valid @RequestBody PropertyRequest request, @AuthenticationPrincipal Jwt jwt) {
//         Property p = new Property();
//         apply(p, request);
//         boolean hasSeller = request.sellerEmail() != null && !request.sellerEmail().isBlank();
//         p.setSellerEmail(hasSeller ? request.sellerEmail().trim().toLowerCase() : jwt.getSubject());
//         p.setSellerName(request.sellerName() != null && !request.sellerName().isBlank()
//                 ? request.sellerName().trim()
//                 : jwt.getClaimAsString("name"));
//         p.setStatus(request.status() != null && STATUSES.contains(request.status()) ? request.status() : "PUBLISHED");
//         if (request.adminRemarks() != null && !request.adminRemarks().isBlank()) {
//             p.setAdminRemarks(request.adminRemarks().trim());
//         }
//         p.setCreatedAt(Instant.now());
//         p.setUpdatedAt(Instant.now());
//         Property saved = repository.save(p);
//         announceIfNewlyPublic(null, saved);
//         if (hasSeller) {
//             notifications.toUser(saved.getSellerEmail(), "PROPERTY", "Property added for you",
//                     "Our team added \"" + saved.getTitle() + "\" to your account.", saved.getId());
//         }
//         return saved;
//     }

//     @PutMapping("/admin/properties/{id}")
//     public Property adminUpdate(@PathVariable String id, @Valid @RequestBody PropertyRequest request) {
//         Property p = repository.findById(id)
//                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
//         String oldStatus = p.getStatus();
//         long oldPrice = p.getAskingPrice();
//         apply(p, request);
//         if (request.sellerName() != null && !request.sellerName().isBlank()) {
//             p.setSellerName(request.sellerName().trim());
//         }
//         if (request.status() != null && STATUSES.contains(request.status())) {
//             p.setStatus(request.status());
//         }
//         if (request.adminRemarks() != null) {
//             p.setAdminRemarks(request.adminRemarks().isBlank() ? null : request.adminRemarks().trim());
//         }
//         p.setUpdatedAt(Instant.now());
//         Property saved = repository.save(p);
//         announceIfNewlyPublic(oldStatus, saved);
//         if (isPublic(saved.getStatus()) && oldPrice > 0 && saved.getAskingPrice() > 0
//                 && saved.getAskingPrice() < oldPrice) {
//             List<String> savers = favourites.findByPropertyId(saved.getId()).stream()
//                     .map(f -> f.getUserEmail()).toList();
//             notifications.toUsers(savers, "PRICE_DROP", "Price drop on a saved property",
//                     "\"" + saved.getTitle() + "\" is now " + money(saved.getAskingPrice())
//                             + ("RENT".equals(saved.getListingType()) ? "/month" : "") + " (was "
//                             + money(oldPrice) + ").",
//                     saved.getId());
//         }
//         return saved;
//     }

//     @DeleteMapping("/admin/properties/{id}")
//     @ResponseStatus(HttpStatus.NO_CONTENT)
//     public void adminDelete(@PathVariable String id) {
//         Property p = repository.findById(id)
//                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
//         favourites.deleteByPropertyId(p.getId());
//         repository.delete(p);
//         notifications.toUser(p.getSellerEmail(), "PROPERTY", "Property removed",
//                 "\"" + p.getTitle() + "\" was removed by the Indo Campas team.", null);
//     }

//     @GetMapping("/admin/properties/{id}")
//     public Property adminGet(@PathVariable String id) {
//         Property p = repository.findById(id)
//                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
//         market.attach(p, market.livePool());
//         return p;
//     }

//     @PatchMapping("/admin/properties/{id}/status")
//     public Property updateStatus(@PathVariable String id, @RequestParam String status,
//             @RequestParam(required = false) String remarks) {
//         if (!List.of("PENDING_VERIFICATION", "VERIFIED", "PUBLISHED", "REJECTED", "NEEDS_INFORMATION").contains(status))
//             throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported property status");
//         Property p = repository.findById(id)
//                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
//         String before = p.getStatus();
//         p.setStatus(status);
//         if (remarks != null && !remarks.isBlank())
//             p.setAdminRemarks(remarks.trim());
//         p.setUpdatedAt(Instant.now());
//         Property saved = repository.save(p);
//         announceIfNewlyPublic(before, saved);
//         String title = "\"" + saved.getTitle() + "\"";
//         String note = saved.getAdminRemarks() == null || saved.getAdminRemarks().isBlank()
//                 ? ""
//                 : " Note from Admin: " + saved.getAdminRemarks();
//         switch (status) {
//             case "PUBLISHED" -> notifications.toUser(saved.getSellerEmail(), "PROPERTY", "Property published",
//                     title + " is live and visible to buyers.", saved.getId());
//             case "VERIFIED" -> notifications.toUser(saved.getSellerEmail(), "PROPERTY", "Property verified",
//                     title + " has been verified." + note, saved.getId());
//             case "REJECTED" -> notifications.toUser(saved.getSellerEmail(), "PROPERTY", "Property rejected",
//                     title + " was rejected." + note, saved.getId());
//             case "NEEDS_INFORMATION" ->
//                 notifications.toUser(saved.getSellerEmail(), "PROPERTY", "More information needed",
//                         "Please update " + title + "." + note, saved.getId());
//             default -> {
//             }
//         }
//         return saved;
//     }

//     private static boolean isPublic(String status) {
//         return "VERIFIED".equals(status) || "PUBLISHED".equals(status);
//     }

//     private static String money(long v) {
//         if (v >= 10_000_000L)
//             return String.format(Locale.ROOT, "\u20B9%.2f Cr", v / 1e7);
//         if (v >= 100_000L)
//             return String.format(Locale.ROOT, "\u20B9%.2f L", v / 1e5);
//         return "\u20B9" + v;
//     }

//     private void announceIfNewlyPublic(String before, Property p) {
//         if (!isPublic(p.getStatus()) || isPublic(before))
//             return;
//         String where = p.getLocality() == null || p.getLocality().isBlank() ? "" : " in " + p.getLocality();
//         boolean rent = "RENT".equals(p.getListingType());
//         notifications.toAudience("BUYER", "NEW_PROPERTY", (rent ? "New rental" : "New property") + where,
//                 p.getTitle() + " \u2022 " + money(p.getAskingPrice()) + (rent ? "/month is now available for rent."
//                         : " is now available."),
//                 p.getId(), p.getSellerEmail());
//     }

//     private Property ownedOrAdmin(String id, Jwt jwt) {
//         Property p = repository.findById(id)
//                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
//         List<String> roles = jwt.getClaimAsStringList("roles");
//         if ((roles == null || !roles.contains("ADMIN")) && !jwt.getSubject().equals(p.getSellerEmail()))
//             throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot modify this property");
//         return p;
//     }

//     private void apply(Property p, PropertyRequest r) {
//         p.setTitle(r.title().trim());
//         p.setCategory(r.category());
//         if (r.listingType() != null && !r.listingType().isBlank()) {
//             p.setListingType(r.listingType());
//         }
//         p.setDescription(r.description());
//         p.setLocality(r.locality().trim());
//         p.setAreaSqFt(r.areaSqFt());
//         p.setAskingPrice(r.askingPrice());
//         p.setLatitude(r.latitude());
//         p.setLongitude(r.longitude());
//         p.setImageUrls(r.imageUrls());
//         p.setBoundaryPoints(r.boundaryPoints());
//     }
// }

package com.indocampas.indoestate.properties.controller;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.favourites.FavouriteRepository;
import com.indocampas.indoestate.notifications.NotificationService;
import com.indocampas.indoestate.properties.dto.PropertyRequest;
import com.indocampas.indoestate.properties.model.Property;
import com.indocampas.indoestate.properties.repository.PropertyRepository;
import com.indocampas.indoestate.properties.service.MarketPriceService;
import com.indocampas.indoestate.savedsearch.service.SavedSearchAlertListener.PropertyPublished;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
public class PropertyController {
    @Autowired
    private ApplicationEventPublisher eventPublisher;
    private final PropertyRepository repository;

    private final NotificationService notifications;
    private final FavouriteRepository favourites;
    private final MarketPriceService market;

    public PropertyController(PropertyRepository repository, NotificationService notifications,
            FavouriteRepository favourites, MarketPriceService market) {
        this.repository = repository;
        this.notifications = notifications;
        this.favourites = favourites;
        this.market = market;
    }

    public record PublicProperty(
            String id,
            String title,
            String category,
            String listingType,
            String description,
            String locality,
            double areaSqFt,
            long askingPrice,
            Double latitude,
            Double longitude,
            List<String> imageUrls,
            String status,
            long views,
            Instant createdAt,
            List<Property.BoundaryPoint> boundaryPoints,
            Long marketPrice,
            Long marketRatePerSqFt,
            Long marketRangeLow,
            Long marketRangeHigh,
            Integer marketComparables,
            String marketConfidence) {

        static PublicProperty of(Property p, MarketPriceService.Estimate e) {
            return new PublicProperty(
                    p.getId(),
                    p.getTitle(),
                    p.getCategory(),
                    p.getListingType(),
                    p.getDescription(),
                    p.getLocality(),
                    p.getAreaSqFt(),
                    p.getAskingPrice(),
                    p.getLatitude(),
                    p.getLongitude(),
                    p.getImageUrls(),
                    p.getStatus(),
                    p.getViews(),
                    p.getCreatedAt(),
                    p.getBoundaryPoints(),
                    e == null ? null : e.marketPrice(),
                    e == null ? null : e.ratePerSqFt(),
                    e == null ? null : e.rangeLow(),
                    e == null ? null : e.rangeHigh(),
                    e == null ? null : e.comparables(),
                    e == null ? null : e.confidence());
        }
    }

    private static final List<String> LIVE = List.of("PUBLISHED", "VERIFIED");

    @GetMapping("/properties")
    public List<PublicProperty> publicProperties(@RequestParam(required = false) String listingType) {
        List<Property> live = market.livePool();
        return live.stream()
                .filter(p -> listingType == null || listingType.isBlank()
                        || p.getListingType().equalsIgnoreCase(listingType))
                .map(p -> PublicProperty.of(p, market.estimate(p, live))).toList();
    }

    @GetMapping("/properties/nearby")
    public List<PublicProperty> nearby(@RequestParam double latitude, @RequestParam double longitude,
            @RequestParam(defaultValue = "25") double radiusKm) {
        if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid coordinates");
        double radius = Math.min(Math.max(radiusKm, 1), 500);
        List<Property> live = market.livePool();
        return live.stream()
                .filter(p -> p.getLatitude() != null && p.getLongitude() != null)
                .filter(p -> distanceKm(latitude, longitude, p.getLatitude(), p.getLongitude()) <= radius)
                .map(p -> PublicProperty.of(p, market.estimate(p, live))).toList();
    }

    @GetMapping("/properties/{id}")
    public PublicProperty publicProperty(@PathVariable String id) {
        Property p = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
        if (!LIVE.contains(p.getStatus()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found");
        p.setViews(p.getViews() + 1);
        repository.save(p);
        return PublicProperty.of(p, market.estimate(p, market.livePool()));
    }

    private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    @GetMapping("/properties/mine")
    public List<Property> myProperties(@AuthenticationPrincipal Jwt jwt) {
        List<Property> mine = repository.findBySellerEmailOrderByCreatedAtDesc(jwt.getSubject());
        market.attachAll(mine, market.livePool());
        return mine;
    }

    @PostMapping("/properties")
    @ResponseStatus(HttpStatus.CREATED)
    public Property create(@Valid @RequestBody PropertyRequest request, @AuthenticationPrincipal Jwt jwt) {
        Property p = new Property();
        apply(p, request);
        p.setSellerEmail(jwt.getSubject());
        p.setSellerName(jwt.getClaimAsString("name"));
        p.setStatus("PUBLISHED");
        p.setCreatedAt(Instant.now());
        p.setUpdatedAt(Instant.now());
        Property saved = repository.save(p);
        String kind = "RENT".equals(saved.getListingType()) ? "for rent" : "for sale";
        notifications.toAdmins("PROPERTY", "New property listed",
                saved.getSellerName() + " listed \"" + saved.getTitle() + "\" " + kind + ".", saved.getId());
        notifications.toUser(jwt.getSubject(), "PROPERTY", "Property published",
                "\"" + saved.getTitle() + "\" is live and visible to buyers.", saved.getId());
        announceIfNewlyPublic(null, saved);
        return saved;
    }

    @PutMapping("/properties/{id}")
    public Property update(@PathVariable String id, @Valid @RequestBody PropertyRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        Property p = ownedOrAdmin(id, jwt);
        List<String> roles = jwt.getClaimAsStringList("roles");
        boolean admin = roles != null && roles.contains("ADMIN");
        String before = p.getStatus();
        if (!admin && ("PENDING_VERIFICATION".equals(before) || "NEEDS_INFORMATION".equals(before)
                || "REJECTED".equals(before))) {
            p.setStatus("PUBLISHED");
            p.setAdminRemarks(null);
        }
        apply(p, request);
        p.setUpdatedAt(Instant.now());
        Property saved = repository.save(p);
        announceIfNewlyPublic(before, saved);
        return saved;
    }

    @DeleteMapping("/properties/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        Property p = ownedOrAdmin(id, jwt);
        favourites.deleteByPropertyId(p.getId());
        repository.delete(p);
    }

    @GetMapping("/admin/properties")
    public List<Property> allForAdmin() {
        List<Property> all = repository.findAll();
        List<Property> live = all.stream().filter(MarketPriceService::isLive).toList();
        market.attachAll(all, live);
        return all;
    }

    private static final List<String> STATUSES = List.of("PENDING_VERIFICATION", "VERIFIED", "PUBLISHED", "REJECTED",
            "NEEDS_INFORMATION");

    @PostMapping("/admin/properties")
    @ResponseStatus(HttpStatus.CREATED)
    public Property adminCreate(@Valid @RequestBody PropertyRequest request, @AuthenticationPrincipal Jwt jwt) {
        Property p = new Property();
        apply(p, request);
        boolean hasSeller = request.sellerEmail() != null && !request.sellerEmail().isBlank();
        p.setSellerEmail(hasSeller ? request.sellerEmail().trim().toLowerCase() : jwt.getSubject());
        p.setSellerName(request.sellerName() != null && !request.sellerName().isBlank()
                ? request.sellerName().trim()
                : jwt.getClaimAsString("name"));
        p.setStatus(request.status() != null && STATUSES.contains(request.status()) ? request.status() : "PUBLISHED");
        if (request.adminRemarks() != null && !request.adminRemarks().isBlank()) {
            p.setAdminRemarks(request.adminRemarks().trim());
        }
        p.setCreatedAt(Instant.now());
        p.setUpdatedAt(Instant.now());
        Property saved = repository.save(p);
        announceIfNewlyPublic(null, saved);
        if (hasSeller) {
            notifications.toUser(saved.getSellerEmail(), "PROPERTY", "Property added for you",
                    "Our team added \"" + saved.getTitle() + "\" to your account.", saved.getId());
        }
        return saved;
    }

    @PutMapping("/admin/properties/{id}")
    public Property adminUpdate(@PathVariable String id, @Valid @RequestBody PropertyRequest request) {
        Property p = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
        String oldStatus = p.getStatus();
        long oldPrice = p.getAskingPrice();
        apply(p, request);
        if (request.sellerName() != null && !request.sellerName().isBlank()) {
            p.setSellerName(request.sellerName().trim());
        }
        if (request.status() != null && STATUSES.contains(request.status())) {
            p.setStatus(request.status());
        }
        if (request.adminRemarks() != null) {
            p.setAdminRemarks(request.adminRemarks().isBlank() ? null : request.adminRemarks().trim());
        }
        p.setUpdatedAt(Instant.now());
        Property saved = repository.save(p);
        announceIfNewlyPublic(oldStatus, saved);
        if (isPublic(saved.getStatus()) && oldPrice > 0 && saved.getAskingPrice() > 0
                && saved.getAskingPrice() < oldPrice) {
            List<String> savers = favourites.findByPropertyId(saved.getId()).stream()
                    .map(f -> f.getUserEmail()).toList();
            notifications.toUsers(savers, "PRICE_DROP", "Price drop on a saved property",
                    "\"" + saved.getTitle() + "\" is now " + money(saved.getAskingPrice())
                            + ("RENT".equals(saved.getListingType()) ? "/month" : "") + " (was "
                            + money(oldPrice) + ").",
                    saved.getId());
        }
        return saved;
    }

    @DeleteMapping("/admin/properties/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void adminDelete(@PathVariable String id) {
        Property p = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
        favourites.deleteByPropertyId(p.getId());
        repository.delete(p);
        notifications.toUser(p.getSellerEmail(), "PROPERTY", "Property removed",
                "\"" + p.getTitle() + "\" was removed by the Indo Campas team.", null);
    }

    @GetMapping("/admin/properties/{id}")
    public Property adminGet(@PathVariable String id) {
        Property p = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
        market.attach(p, market.livePool());
        return p;
    }

    @PatchMapping("/admin/properties/{id}/status")
    public Property updateStatus(@PathVariable String id, @RequestParam String status,
            @RequestParam(required = false) String remarks) {
        if (!List.of("PENDING_VERIFICATION", "VERIFIED", "PUBLISHED", "REJECTED", "NEEDS_INFORMATION").contains(status))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported property status");
        Property p = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
        String before = p.getStatus();
        p.setStatus(status);
        if (remarks != null && !remarks.isBlank())
            p.setAdminRemarks(remarks.trim());
        p.setUpdatedAt(Instant.now());
        Property saved = repository.save(p);
        announceIfNewlyPublic(before, saved);
        String title = "\"" + saved.getTitle() + "\"";
        String note = saved.getAdminRemarks() == null || saved.getAdminRemarks().isBlank()
                ? ""
                : " Note from Admin: " + saved.getAdminRemarks();
        switch (status) {
            case "PUBLISHED" -> notifications.toUser(saved.getSellerEmail(), "PROPERTY", "Property published",
                    title + " is live and visible to buyers.", saved.getId());
            case "VERIFIED" -> notifications.toUser(saved.getSellerEmail(), "PROPERTY", "Property verified",
                    title + " has been verified." + note, saved.getId());
            case "REJECTED" -> notifications.toUser(saved.getSellerEmail(), "PROPERTY", "Property rejected",
                    title + " was rejected." + note, saved.getId());
            case "NEEDS_INFORMATION" ->
                notifications.toUser(saved.getSellerEmail(), "PROPERTY", "More information needed",
                        "Please update " + title + "." + note, saved.getId());
            default -> {
            }
        }
        return saved;
    }

    private static boolean isPublic(String status) {
        return "VERIFIED".equals(status) || "PUBLISHED".equals(status);
    }

    private static String money(long v) {
        if (v >= 10_000_000L)
            return String.format(Locale.ROOT, "\u20B9%.2f Cr", v / 1e7);
        if (v >= 100_000L)
            return String.format(Locale.ROOT, "\u20B9%.2f L", v / 1e5);
        return "\u20B9" + v;
    }

    private void announceIfNewlyPublic(String before, Property p) {
        if (!isPublic(p.getStatus()) || isPublic(before))
            return;
        if (eventPublisher != null)
            eventPublisher.publishEvent(new PropertyPublished(p));
        String where = p.getLocality() == null || p.getLocality().isBlank() ? "" : " in " + p.getLocality();
        boolean rent = "RENT".equals(p.getListingType());
        notifications.toAudience("BUYER", "NEW_PROPERTY", (rent ? "New rental" : "New property") + where,
                p.getTitle() + " \u2022 " + money(p.getAskingPrice()) + (rent ? "/month is now available for rent."
                        : " is now available."),
                p.getId(), p.getSellerEmail());
    }

    private Property ownedOrAdmin(String id, Jwt jwt) {
        Property p = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
        List<String> roles = jwt.getClaimAsStringList("roles");
        if ((roles == null || !roles.contains("ADMIN")) && !jwt.getSubject().equals(p.getSellerEmail()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot modify this property");
        return p;
    }

    private void apply(Property p, PropertyRequest r) {
        p.setTitle(r.title().trim());
        p.setCategory(r.category());
        if (r.listingType() != null && !r.listingType().isBlank()) {
            p.setListingType(r.listingType());
        }
        p.setDescription(r.description());
        p.setLocality(r.locality().trim());
        p.setAreaSqFt(r.areaSqFt());
        p.setAskingPrice(r.askingPrice());
        p.setLatitude(r.latitude());
        p.setLongitude(r.longitude());
        p.setImageUrls(r.imageUrls());
        p.setBoundaryPoints(r.boundaryPoints());
    }
}