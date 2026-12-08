// package com.indocampas.indoestate.advertisements.controller;

// import java.time.Instant;
// import java.util.ArrayList;
// import java.util.List;
// import java.util.Locale;

// import jakarta.validation.Valid;
// import jakarta.validation.constraints.NotBlank;
// import jakarta.validation.constraints.Pattern;
// import jakarta.validation.constraints.Size;

// import org.springframework.http.HttpStatus;
// import org.springframework.security.core.annotation.AuthenticationPrincipal;
// import org.springframework.security.oauth2.jwt.Jwt;
// import org.springframework.web.bind.annotation.DeleteMapping;
// import org.springframework.web.bind.annotation.GetMapping;
// import org.springframework.web.bind.annotation.PatchMapping;
// import org.springframework.web.bind.annotation.PathVariable;
// import org.springframework.web.bind.annotation.PostMapping;
// import org.springframework.web.bind.annotation.PutMapping;
// import org.springframework.web.bind.annotation.RequestBody;
// import org.springframework.web.bind.annotation.RequestMapping;
// import org.springframework.web.bind.annotation.ResponseStatus;
// import org.springframework.web.bind.annotation.RestController;
// import org.springframework.web.server.ResponseStatusException;

// import com.indocampas.indoestate.advertisements.model.Advertisement;
// import com.indocampas.indoestate.advertisements.repository.AdvertisementRepository;

// @RestController
// @RequestMapping("/api/v1")
// public class AdvertisementController {
//     private final AdvertisementRepository advertisements;

//     private final com.indocampas.indoestate.notifications.NotificationService notifications;

//     public AdvertisementController(AdvertisementRepository advertisements,
//             com.indocampas.indoestate.notifications.NotificationService notifications) {
//         this.advertisements = advertisements;
//         this.notifications = notifications;
//     }

//     private void announce(Advertisement ad) {
//         String text = ad.getTitle() != null && !ad.getTitle().isBlank() ? ad.getTitle() : ad.getDescription();
//         notifications.toAudience(ad.getTargetAudience(), "AD", "New offer from Indo Campas",
//                 text == null || text.isBlank() ? "Open the app to see our latest offer." : text, ad.getId(), null);
//     }

//     public record AdvertisementRequest(
//             @Size(max = 140) String title,
//             @Size(max = 1500) String description,
//             @Size(max = 2000) String mediaUrl,
//             @Pattern(regexp = "^$|^(IMAGE|VIDEO)$") String mediaType,
//             @Size(max = 2000) String imageUrl,
//             @Size(max = 2000) String targetUrl,
//             @NotBlank @Pattern(regexp = "^(All|Buyer|Seller)$") String targetAudience,
//             Boolean active) {
//     }

//     public record ActiveRequest(Boolean active) {
//     }

//     @GetMapping("/advertisements")
//     public List<Advertisement> activeForCurrentUser(@AuthenticationPrincipal Jwt jwt,
//             @org.springframework.web.bind.annotation.RequestParam(required = false) String audience) {
//         if (audience == null || !List.of("Buyer", "Seller").contains(audience)) {
//             audience = currentAudience(jwt);
//         }
//         return advertisements.findByActiveTrueAndTargetAudienceInOrderByCreatedAtDesc(
//                 List.of("All", audience));
//     }

//     @GetMapping("/admin/advertisements")
//     public List<Advertisement> allForAdmin() {
//         return advertisements.findAllByOrderByCreatedAtDesc();
//     }

//     @PostMapping("/admin/advertisements")
//     @ResponseStatus(HttpStatus.CREATED)
//     public Advertisement create(@Valid @RequestBody AdvertisementRequest request) {
//         Advertisement ad = new Advertisement();
//         apply(ad, request);
//         Instant now = Instant.now();
//         ad.setActive(Boolean.TRUE.equals(request.active()));
//         ad.setCreatedAt(now);
//         ad.setUpdatedAt(now);
//         Advertisement saved = advertisements.save(ad);
//         if (saved.isActive())
//             announce(saved);
//         return saved;
//     }

//     @PutMapping("/admin/advertisements/{id}")
//     public Advertisement update(@PathVariable String id,
//             @Valid @RequestBody AdvertisementRequest request) {
//         Advertisement ad = advertisements.findById(id)
//                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Advertisement not found."));
//         boolean wasActive = ad.isActive();
//         apply(ad, request);
//         if (request.active() != null) {
//             ad.setActive(request.active());
//         }
//         ad.setUpdatedAt(Instant.now());
//         Advertisement saved = advertisements.save(ad);
//         if (!wasActive && saved.isActive())
//             announce(saved);
//         return saved;
//     }

//     @PatchMapping("/admin/advertisements/{id}/active")
//     public Advertisement setActive(@PathVariable String id, @RequestBody ActiveRequest request) {
//         if (request.active() == null) {
//             throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Active status is required.");
//         }
//         Advertisement ad = advertisements.findById(id)
//                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Advertisement not found."));
//         boolean wasActive = ad.isActive();
//         ad.setActive(request.active());
//         ad.setUpdatedAt(Instant.now());
//         Advertisement saved = advertisements.save(ad);
//         if (!wasActive && saved.isActive())
//             announce(saved);
//         return saved;
//     }

//     @DeleteMapping("/admin/advertisements/{id}")
//     @ResponseStatus(HttpStatus.NO_CONTENT)
//     public void delete(@PathVariable String id) {
//         Advertisement ad = advertisements.findById(id)
//                 .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Advertisement not found."));
//         advertisements.delete(ad);
//     }

//     private void apply(Advertisement ad, AdvertisementRequest request) {
//         String mediaUrl = clean(request.mediaUrl());
//         String imageUrl = clean(request.imageUrl());

//         if (mediaUrl.isEmpty() && imageUrl.isEmpty()) {
//             throw new ResponseStatusException(
//                     HttpStatus.BAD_REQUEST,
//                     "Upload an image or video before saving the advertisement.");
//         }

//         String mediaType = clean(request.mediaType()).toUpperCase(Locale.ROOT);

//         if (mediaType.isEmpty()) {
//             String candidate = mediaUrl.isEmpty() ? imageUrl : mediaUrl;
//             String lower = candidate.toLowerCase(Locale.ROOT);

//             mediaType = (lower.endsWith(".mp4")
//                     || lower.endsWith(".m4v")
//                     || lower.endsWith(".webm")
//                     || lower.endsWith(".mov"))
//                             ? "VIDEO"
//                             : "IMAGE";
//         }

//         ad.setTitle(clean(request.title()));
//         ad.setDescription(clean(request.description()));
//         ad.setMediaUrl(mediaUrl);
//         ad.setMediaType(mediaType);
//         ad.setImageUrl(imageUrl);
//         ad.setTargetUrl(clean(request.targetUrl()));
//         ad.setTargetAudience(request.targetAudience().trim());
//     }

//     private String currentAudience(Jwt jwt) {
//         if (jwt == null)
//             return "Buyer";
//         List<String> roles = jwt.getClaimAsStringList("roles");
//         if (roles == null)
//             roles = new ArrayList<>();
//         if (roles.contains("SELLER"))
//             return "Seller";
//         return "Buyer";
//     }

//     private String clean(String value) {
//         return value == null ? "" : value.trim();
//     }
// }

package com.indocampas.indoestate.advertisements.controller;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.advertisements.model.Advertisement;
import com.indocampas.indoestate.advertisements.repository.AdvertisementRepository;

@RestController
@RequestMapping("/api/v1")
public class AdvertisementController {
    private final AdvertisementRepository advertisements;

    private final com.indocampas.indoestate.notifications.NotificationService notifications;

    public AdvertisementController(AdvertisementRepository advertisements,
            com.indocampas.indoestate.notifications.NotificationService notifications) {
        this.advertisements = advertisements;
        this.notifications = notifications;
    }

    private static boolean isLiveNow(Advertisement ad) {
        Instant now = Instant.now();
        return ad.isActive()
                && (ad.getStartAt() == null || !ad.getStartAt().isAfter(now))
                && (ad.getEndAt() == null || ad.getEndAt().isAfter(now));
    }

    private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private void announce(Advertisement ad) {
        if (!isLiveNow(ad) || ad.hasLocation())
            return;
        String text = ad.getTitle() != null && !ad.getTitle().isBlank() ? ad.getTitle() : ad.getDescription();
        notifications.toAudience(ad.getTargetAudience(), "AD", "New offer from Indo Campas",
                text == null || text.isBlank() ? "Open the app to see our latest offer." : text, ad.getId(), null);
    }

    public record AdvertisementRequest(
            @Size(max = 140) String title,
            @Size(max = 1500) String description,
            @Size(max = 2000) String mediaUrl,
            @Pattern(regexp = "^$|^(IMAGE|VIDEO)$") String mediaType,
            @Size(max = 2000) String imageUrl,
            @Size(max = 2000) String targetUrl,
            @NotBlank @Pattern(regexp = "^(All|Buyer|Seller)$") String targetAudience,
            Boolean active,
            java.time.Instant startAt,
            java.time.Instant endAt,
            @Size(max = 200) String locationName,
            @jakarta.validation.constraints.DecimalMin("-90") @jakarta.validation.constraints.DecimalMax("90") Double latitude,
            @jakarta.validation.constraints.DecimalMin("-180") @jakarta.validation.constraints.DecimalMax("180") Double longitude,
            @jakarta.validation.constraints.DecimalMin("0.1") @jakarta.validation.constraints.DecimalMax("2000") Double radiusKm) {
    }

    public record ActiveRequest(Boolean active) {
    }

    @GetMapping("/advertisements")
    public List<Advertisement> activeForCurrentUser(@AuthenticationPrincipal Jwt jwt,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String audience,
            @org.springframework.web.bind.annotation.RequestParam(required = false) Double lat,
            @org.springframework.web.bind.annotation.RequestParam(required = false) Double lng) {
        if (audience == null || !List.of("Buyer", "Seller").contains(audience)) {
            audience = currentAudience(jwt);
        }
        return advertisements.findByActiveTrueAndTargetAudienceInOrderByCreatedAtDesc(
                List.of("All", audience)).stream()
                .filter(AdvertisementController::isLiveNow)
                .filter(ad -> {
                    if (!ad.hasLocation())
                        return true;
                    if (lat == null || lng == null)
                        return false;
                    double radius = ad.getRadiusKm() == null ? 25.0 : ad.getRadiusKm();
                    return distanceKm(lat, lng, ad.getLatitude(), ad.getLongitude()) <= radius;
                })
                .toList();
    }

    @GetMapping("/admin/advertisements")
    public List<Advertisement> allForAdmin() {
        return advertisements.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping("/admin/advertisements")
    @ResponseStatus(HttpStatus.CREATED)
    public Advertisement create(@Valid @RequestBody AdvertisementRequest request) {
        Advertisement ad = new Advertisement();
        apply(ad, request);
        Instant now = Instant.now();
        ad.setActive(Boolean.TRUE.equals(request.active()));
        ad.setCreatedAt(now);
        ad.setUpdatedAt(now);
        Advertisement saved = advertisements.save(ad);
        if (saved.isActive())
            announce(saved);
        return saved;
    }

    @PutMapping("/admin/advertisements/{id}")
    public Advertisement update(@PathVariable String id,
            @Valid @RequestBody AdvertisementRequest request) {
        Advertisement ad = advertisements.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Advertisement not found."));
        boolean wasActive = ad.isActive();
        apply(ad, request);
        if (request.active() != null) {
            ad.setActive(request.active());
        }
        ad.setUpdatedAt(Instant.now());
        Advertisement saved = advertisements.save(ad);
        if (!wasActive && saved.isActive())
            announce(saved);
        return saved;
    }

    @PatchMapping("/admin/advertisements/{id}/active")
    public Advertisement setActive(@PathVariable String id, @RequestBody ActiveRequest request) {
        if (request.active() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Active status is required.");
        }
        Advertisement ad = advertisements.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Advertisement not found."));
        boolean wasActive = ad.isActive();
        ad.setActive(request.active());
        ad.setUpdatedAt(Instant.now());
        Advertisement saved = advertisements.save(ad);
        if (!wasActive && saved.isActive())
            announce(saved);
        return saved;
    }

    @DeleteMapping("/admin/advertisements/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        Advertisement ad = advertisements.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Advertisement not found."));
        advertisements.delete(ad);
    }

    private void apply(Advertisement ad, AdvertisementRequest request) {
        String mediaUrl = clean(request.mediaUrl());
        String imageUrl = clean(request.imageUrl());

        if (mediaUrl.isEmpty() && imageUrl.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Upload an image or video before saving the advertisement.");
        }

        String mediaType = clean(request.mediaType()).toUpperCase(Locale.ROOT);

        if (mediaType.isEmpty()) {
            String candidate = mediaUrl.isEmpty() ? imageUrl : mediaUrl;
            String lower = candidate.toLowerCase(Locale.ROOT);

            mediaType = (lower.endsWith(".mp4")
                    || lower.endsWith(".m4v")
                    || lower.endsWith(".webm")
                    || lower.endsWith(".mov"))
                            ? "VIDEO"
                            : "IMAGE";
        }

        ad.setTitle(clean(request.title()));
        ad.setDescription(clean(request.description()));
        ad.setMediaUrl(mediaUrl);
        ad.setMediaType(mediaType);
        ad.setImageUrl(imageUrl);
        ad.setTargetUrl(clean(request.targetUrl()));
        ad.setTargetAudience(request.targetAudience().trim());
    }

    private String currentAudience(Jwt jwt) {
        if (jwt == null)
            return "Buyer";
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null)
            roles = new ArrayList<>();
        if (roles.contains("SELLER"))
            return "Seller";
        return "Buyer";
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }
}