package com.indocampas.indoestate.savedsearch.controller;

import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.savedsearch.model.SavedSearch;
import com.indocampas.indoestate.savedsearch.repository.SavedSearchRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/v1/saved-searches")
public class SavedSearchController {
    private final SavedSearchRepository repository;

    public SavedSearchController(SavedSearchRepository repository) {
        this.repository = repository;
    }

    public record SavedSearchRequest(@NotBlank String name, String listingType, String locality,
            String category, Long minPrice, Long maxPrice, Double minAreaSqFt,
            Double maxAreaSqFt, Boolean alertsEnabled) {
    }

    @GetMapping
    public List<SavedSearch> list(@AuthenticationPrincipal Jwt jwt) {
        return repository.findByUserEmailOrderByUpdatedAtDesc(jwt.getSubject());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SavedSearch create(@Valid @RequestBody SavedSearchRequest request, @AuthenticationPrincipal Jwt jwt) {
        validate(request);
        SavedSearch search = new SavedSearch();
        search.setUserEmail(jwt.getSubject());
        apply(search, request);
        search.setCreatedAt(Instant.now());
        search.setUpdatedAt(Instant.now());
        return repository.save(search);
    }

    @PutMapping("/{id}")
    public SavedSearch update(@PathVariable String id, @Valid @RequestBody SavedSearchRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        validate(request);
        SavedSearch search = owned(id, jwt.getSubject());
        apply(search, request);
        search.setUpdatedAt(Instant.now());
        return repository.save(search);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        repository.delete(owned(id, jwt.getSubject()));
    }

    private SavedSearch owned(String id, String email) {
        SavedSearch search = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!email.equals(search.getUserEmail()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return search;
    }

    private static void validate(SavedSearchRequest r) {
        if (r.minPrice() != null && r.maxPrice() != null && r.minPrice() > r.maxPrice())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum price cannot exceed maximum price");
        if (r.minAreaSqFt() != null && r.maxAreaSqFt() != null && r.minAreaSqFt() > r.maxAreaSqFt())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum area cannot exceed maximum area");
        if (r.minPrice() != null && r.minPrice() < 0 || r.maxPrice() != null && r.maxPrice() < 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Prices must be non-negative");
    }

    private static void apply(SavedSearch s, SavedSearchRequest r) {
        s.setName(r.name().trim());
        s.setListingType(r.listingType());
        s.setLocality(blankToNull(r.locality()));
        s.setCategory(blankToNull(r.category()));
        s.setMinPrice(r.minPrice());
        s.setMaxPrice(r.maxPrice());
        s.setMinAreaSqFt(r.minAreaSqFt());
        s.setMaxAreaSqFt(r.maxAreaSqFt());
        if (r.alertsEnabled() != null)
            s.setAlertsEnabled(r.alertsEnabled());
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
