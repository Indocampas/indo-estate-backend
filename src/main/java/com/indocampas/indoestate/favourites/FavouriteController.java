package com.indocampas.indoestate.favourites;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/favourites")
public class FavouriteController {

    private final FavouriteRepository repo;

    public FavouriteController(FavouriteRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Map<String, String>> mine(@AuthenticationPrincipal Jwt jwt) {
        return repo.findByUserEmailOrderByCreatedAtDesc(jwt.getSubject()).stream()
                .map(f -> Map.of("propertyId", f.getPropertyId())).toList();
    }

    @PutMapping("/{propertyId}")
    public Map<String, Boolean> add(@PathVariable String propertyId, @AuthenticationPrincipal Jwt jwt) {
        if (!repo.existsByUserEmailAndPropertyId(jwt.getSubject(), propertyId)) {
            Favourite f = new Favourite();
            f.setUserEmail(jwt.getSubject());
            f.setPropertyId(propertyId);
            f.setCreatedAt(Instant.now());
            repo.save(f);
        }
        return Map.of("saved", true);
    }

    @DeleteMapping("/{propertyId}")
    public Map<String, Boolean> remove(@PathVariable String propertyId, @AuthenticationPrincipal Jwt jwt) {
        repo.deleteByUserEmailAndPropertyId(jwt.getSubject(), propertyId);
        return Map.of("saved", false);
    }
}
