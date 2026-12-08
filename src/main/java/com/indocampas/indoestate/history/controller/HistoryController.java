package com.indocampas.indoestate.history.controller;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.indocampas.indoestate.history.dto.ViewHistory;
import com.indocampas.indoestate.history.repository.ViewHistoryRepository;

@RestController
@RequestMapping("/api/v1/history")
public class HistoryController {

    private final ViewHistoryRepository repo;

    public HistoryController(ViewHistoryRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Map<String, Object>> mine(@AuthenticationPrincipal Jwt jwt) {
        return repo.findByUserEmailOrderByViewedAtDesc(jwt.getSubject(), PageRequest.of(0, 100)).stream()
                .map(h -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("propertyId", h.getPropertyId());
                    row.put("viewedAt", h.getViewedAt());
                    row.put("viewCount", h.getViewCount());
                    return row;
                }).toList();
    }

    @PostMapping("/{propertyId}")
    public Map<String, Boolean> record(@PathVariable String propertyId, @AuthenticationPrincipal Jwt jwt) {
        String email = jwt.getSubject();
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                ViewHistory h = repo.findByUserEmailAndPropertyId(email, propertyId).orElseGet(() -> {
                    ViewHistory n = new ViewHistory();
                    n.setUserEmail(email);
                    n.setPropertyId(propertyId);
                    n.setFirstViewedAt(Instant.now());
                    return n;
                });
                h.setViewedAt(Instant.now());
                h.setViewCount(h.getViewCount() + 1);
                repo.save(h);
                break;
            } catch (DuplicateKeyException race) {
            }
        }
        return Map.of("recorded", true);
    }

    @DeleteMapping("/{propertyId}")
    public Map<String, Boolean> remove(@PathVariable String propertyId, @AuthenticationPrincipal Jwt jwt) {
        repo.deleteByUserEmailAndPropertyId(jwt.getSubject(), propertyId);
        return Map.of("removed", true);
    }

    @DeleteMapping
    public Map<String, Boolean> clear(@AuthenticationPrincipal Jwt jwt) {
        repo.deleteByUserEmail(jwt.getSubject());
        return Map.of("cleared", true);
    }
}
