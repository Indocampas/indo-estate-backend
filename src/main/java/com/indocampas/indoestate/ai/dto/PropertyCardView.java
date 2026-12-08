// package com.indocampas.indoestate.ai.dto;

// public record PropertyCardView(
//         String id,
//         String title,
//         String category,
//         String locality,
//         double areaSqFt,
//         long askingPrice,
//         String imageUrl,
//         int imageCount,
//         Double latitude,
//         Double longitude,
//         boolean verified,
//         Double distanceKm,
//         Long aiEstimatedMarketValue) {
// }


package com.indocampas.indoestate.ai.dto;

public record PropertyCardView(
        String id,
        String title,
        String category,
        String listingType,
        String locality,
        double areaSqFt,
        long askingPrice,
        String imageUrl,
        int imageCount,
        Double latitude,
        Double longitude,
        boolean verified,
        Double distanceKm,
        Long aiEstimatedMarketValue) {
}

