package com.indocampas.indoestate.savedsearch.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import com.indocampas.indoestate.properties.model.Property;
import com.indocampas.indoestate.properties.service.MarketPriceService;

@RestController
@RequestMapping("/api/v1/market-insights")
public class MarketInsightsController {
    private static final int MIN_SAMPLE_SIZE = 3;
    private final MarketPriceService market;

    public MarketInsightsController(MarketPriceService market) {
        this.market = market;
    }

    public record Insights(String locality, String listingType, String category, int sampleCount,
            boolean sufficientData, Long averageAskingPrice, Long medianAskingPrice,
            Long averagePricePerSqFt, Long medianPricePerSqFt, Long lowestAskingPrice,
            Long highestAskingPrice, boolean historicalTrendAvailable, String note) {
    }

    @GetMapping
    public Insights get(@RequestParam String locality,
            @RequestParam(defaultValue = "SALE") String listingType,
            @RequestParam(required = false) String category) {
        if (locality == null || locality.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Locality is required");
        if (!"RENT".equalsIgnoreCase(listingType) && !"SALE".equalsIgnoreCase(listingType))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "listingType must be SALE or RENT");
        String kind = "RENT".equalsIgnoreCase(listingType) ? "RENT" : "SALE";
        List<Property> matches = market.livePool().stream()
                .filter(p -> p.getLocality() != null && p.getLocality().equalsIgnoreCase(locality.trim()))
                .filter(p -> kind.equalsIgnoreCase(p.getListingType()))
                .filter(p -> category == null || category.isBlank()
                        || (p.getCategory() != null && p.getCategory().equalsIgnoreCase(category.trim())))
                .filter(p -> p.getAskingPrice() > 0)
                .toList();
        List<Long> prices = matches.stream().map(Property::getAskingPrice).sorted().toList();
        List<Long> rates = matches.stream().filter(p -> p.getAreaSqFt() > 0)
                .map(p -> Math.round((double) p.getAskingPrice() / p.getAreaSqFt())).sorted().toList();
        int count = prices.size();
        boolean sufficient = count >= MIN_SAMPLE_SIZE;
        return new Insights(locality.trim(), kind, blank(category), count, sufficient,
                sufficient ? Math.round(prices.stream().mapToLong(Long::longValue).average().orElse(0)) : null,
                sufficient ? median(prices) : null,
                sufficient && rates.size() >= MIN_SAMPLE_SIZE
                        ? Math.round(rates.stream().mapToLong(Long::longValue).average().orElse(0))
                        : null,
                sufficient && rates.size() >= MIN_SAMPLE_SIZE ? median(rates) : null,
                sufficient ? prices.get(0) : null,
                sufficient ? prices.get(prices.size() - 1) : null,
                false,
                sufficient
                        ? "Based on currently published and verified listings. These are asking-price statistics, not completed transaction prices. Historical trends are unavailable until periodic snapshots are collected."
                        : "Insufficient published listings for reliable locality insights. At least " + MIN_SAMPLE_SIZE
                                + " matching properties are required.");
    }

    private static Long median(List<Long> values) {
        if (values.isEmpty())
            return null;
        int middle = values.size() / 2;
        return values.size() % 2 == 1 ? values.get(middle)
                : Math.round(((double) values.get(middle - 1) + values.get(middle)) / 2.0);
    }

    private static String blank(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
