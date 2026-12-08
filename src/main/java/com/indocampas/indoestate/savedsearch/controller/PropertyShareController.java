package com.indocampas.indoestate.savedsearch.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import com.indocampas.indoestate.properties.repository.PropertyRepository;

@RestController
@RequestMapping("/api/v1/properties")
public class PropertyShareController {
    private final PropertyRepository properties;
    private final String publicBaseUrl;

    public PropertyShareController(PropertyRepository properties,
            @Value("${app.public-base-url:}") String publicBaseUrl) {
        this.properties = properties;
        this.publicBaseUrl = publicBaseUrl == null ? "" : publicBaseUrl.trim().replaceAll("/+$", "");
    }

    public record ShareLink(String propertyId, String shareUrl) {
    }

    @GetMapping("/{id}/share-link")
    public ShareLink shareLink(@PathVariable String id) {
        var property = properties.findById(id)
                .filter(p -> "PUBLISHED".equals(p.getStatus()) || "VERIFIED".equals(p.getStatus()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
        if (publicBaseUrl.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Property sharing is not configured. Set app.public-base-url to the public Flutter web domain.");
        }
        return new ShareLink(property.getId(), publicBaseUrl + "/property/" + property.getId());
    }
}
