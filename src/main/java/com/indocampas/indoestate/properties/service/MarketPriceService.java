// package com.indocampas.indoestate.properties.service;

// import java.util.ArrayList;
// import java.util.List;
// import java.util.Objects;

// import org.springframework.stereotype.Service;

// import com.indocampas.indoestate.properties.model.Property;
// import com.indocampas.indoestate.properties.repository.PropertyRepository;

// @Service
// public class MarketPriceService {

//     public static final long FALLBACK_RATE_PER_SQFT = 800;

//     private static final int MIN_COMPARABLES = 3;
//     private static final double NEARBY_KM = 25;
//     private static final List<String> LIVE = List.of("PUBLISHED", "VERIFIED");

//     private final PropertyRepository repository;

//     public MarketPriceService(PropertyRepository repository) {
//         this.repository = repository;
//     }

//     public record Estimate(
//             long marketPrice,
//             long ratePerSqFt,
//             long rangeLow,
//             long rangeHigh,
//             int comparables,
//             String confidence) {
//     }

//     public List<Property> livePool() {
//         return repository.findByStatusInOrderByCreatedAtDesc(LIVE);
//     }

//     public static boolean isLive(Property p) {
//         return p != null && LIVE.contains(p.getStatus());
//     }

//     public Estimate estimate(Property target, List<Property> pool) {
//         double area = target.getAreaSqFt();
//         if (area <= 0) {
//             return null;
//         }

//         List<Property> sameType = new ArrayList<>();
//         for (Property c : pool) {
//             if (Objects.equals(c.getId(), target.getId()))
//                 continue;
//             if (!Objects.equals(c.getCategory(), target.getCategory()))
//                 continue;
//             if (c.getAskingPrice() <= 0 || c.getAreaSqFt() <= 0)
//                 continue;
//             sameType.add(c);
//         }

//         List<Property> comps = sameLocality(sameType, target);
//         if (comps.size() < MIN_COMPARABLES)
//             comps = nearby(sameType, target);
//         if (comps.size() < MIN_COMPARABLES)
//             comps = sameType;

//         if (comps.isEmpty()) {
//             long price = Math.round(area * FALLBACK_RATE_PER_SQFT);
//             return new Estimate(price, FALLBACK_RATE_PER_SQFT,
//                     Math.round(price * 0.9), Math.round(price * 1.1), 0, "Low");
//         }

//         List<Double> rates = new ArrayList<>();
//         for (Property c : comps) {
//             rates.add(c.getAskingPrice() / c.getAreaSqFt());
//         }
//         rates.sort(Double::compare);
//         List<Double> trimmed = dropOutliers(rates);

//         double median = percentile(trimmed, 0.5);
//         double low = trimmed.size() >= 4 ? percentile(trimmed, 0.25) : median * 0.9;
//         double high = trimmed.size() >= 4 ? percentile(trimmed, 0.75) : median * 1.1;

//         int n = trimmed.size();
//         String confidence = n >= 5 ? "High" : n >= MIN_COMPARABLES ? "Medium" : "Low";

//         return new Estimate(
//                 Math.round(median * area),
//                 Math.round(median),
//                 Math.round(low * area),
//                 Math.round(high * area),
//                 n,
//                 confidence);
//     }

//     public void attach(Property p, List<Property> pool) {
//         Estimate e = estimate(p, pool);
//         if (e == null)
//             return;
//         p.setMarketPrice(e.marketPrice());
//         p.setMarketRatePerSqFt(e.ratePerSqFt());
//         p.setMarketRangeLow(e.rangeLow());
//         p.setMarketRangeHigh(e.rangeHigh());
//         p.setMarketComparables(e.comparables());
//         p.setMarketConfidence(e.confidence());
//     }

//     public void attachAll(List<Property> targets, List<Property> pool) {
//         for (Property p : targets) {
//             attach(p, pool);
//         }
//     }

//     private static List<Property> sameLocality(List<Property> list, Property target) {
//         String loc = target.getLocality() == null ? "" : target.getLocality().trim();
//         if (loc.isEmpty())
//             return List.of();
//         List<Property> out = new ArrayList<>();
//         for (Property c : list) {
//             if (c.getLocality() != null && c.getLocality().trim().equalsIgnoreCase(loc)) {
//                 out.add(c);
//             }
//         }
//         return out;
//     }

//     private static List<Property> nearby(List<Property> list, Property target) {
//         if (target.getLatitude() == null || target.getLongitude() == null)
//             return List.of();
//         List<Property> out = new ArrayList<>();
//         for (Property c : list) {
//             if (c.getLatitude() == null || c.getLongitude() == null)
//                 continue;
//             double km = distanceKm(target.getLatitude(), target.getLongitude(),
//                     c.getLatitude(), c.getLongitude());
//             if (km <= NEARBY_KM)
//                 out.add(c);
//         }
//         return out;
//     }

//     private static List<Double> dropOutliers(List<Double> sorted) {
//         if (sorted.size() < 5)
//             return sorted;
//         double q1 = percentile(sorted, 0.25);
//         double q3 = percentile(sorted, 0.75);
//         double iqr = q3 - q1;
//         double lo = q1 - 1.5 * iqr;
//         double hi = q3 + 1.5 * iqr;
//         List<Double> kept = new ArrayList<>();
//         for (double r : sorted) {
//             if (r >= lo && r <= hi)
//                 kept.add(r);
//         }
//         return kept.isEmpty() ? sorted : kept;
//     }

//     private static double percentile(List<Double> sorted, double p) {
//         if (sorted.size() == 1)
//             return sorted.get(0);
//         double pos = (sorted.size() - 1) * p;
//         int lower = (int) Math.floor(pos);
//         int upper = Math.min(lower + 1, sorted.size() - 1);
//         return sorted.get(lower) + (sorted.get(upper) - sorted.get(lower)) * (pos - lower);
//     }

//     private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
//         double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
//         double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
//                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
//                         * Math.sin(dLon / 2) * Math.sin(dLon / 2);
//         return 6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
//     }
// }

package com.indocampas.indoestate.properties.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.indocampas.indoestate.properties.model.Property;
import com.indocampas.indoestate.properties.repository.PropertyRepository;

@Service
public class MarketPriceService {

    public static final long FALLBACK_RATE_PER_SQFT = 800;

    private static final int MIN_COMPARABLES = 3;
    private static final double NEARBY_KM = 25;
    private static final List<String> LIVE = List.of("PUBLISHED", "VERIFIED");

    private final PropertyRepository repository;

    public MarketPriceService(PropertyRepository repository) {
        this.repository = repository;
    }

    public record Estimate(
            long marketPrice,
            long ratePerSqFt,
            long rangeLow,
            long rangeHigh,
            int comparables,
            String confidence) {
    }

    public List<Property> livePool() {
        return repository.findByStatusInOrderByCreatedAtDesc(LIVE);
    }

    public static boolean isLive(Property p) {
        return p != null && LIVE.contains(p.getStatus());
    }

    public Estimate estimate(Property target, List<Property> pool) {
        double area = target.getAreaSqFt();
        if (area <= 0) {
            return null;
        }

        List<Property> sameType = new ArrayList<>();
        for (Property c : pool) {
            if (Objects.equals(c.getId(), target.getId()))
                continue;
            if (!Objects.equals(c.getCategory(), target.getCategory()))
                continue;
            if (!Objects.equals(c.getListingType(), target.getListingType()))
                continue;
            if (c.getAskingPrice() <= 0 || c.getAreaSqFt() <= 0)
                continue;
            sameType.add(c);
        }

        List<Property> comps = sameLocality(sameType, target);
        if (comps.size() < MIN_COMPARABLES)
            comps = nearby(sameType, target);
        if (comps.size() < MIN_COMPARABLES)
            comps = sameType;

        if (comps.isEmpty()) {
            if ("RENT".equals(target.getListingType()))
                return null;
            long price = Math.round(area * FALLBACK_RATE_PER_SQFT);
            return new Estimate(price, FALLBACK_RATE_PER_SQFT,
                    Math.round(price * 0.9), Math.round(price * 1.1), 0, "Low");
        }

        List<Double> rates = new ArrayList<>();
        for (Property c : comps) {
            rates.add(c.getAskingPrice() / c.getAreaSqFt());
        }
        rates.sort(Double::compare);
        List<Double> trimmed = dropOutliers(rates);

        double median = percentile(trimmed, 0.5);
        double low = trimmed.size() >= 4 ? percentile(trimmed, 0.25) : median * 0.9;
        double high = trimmed.size() >= 4 ? percentile(trimmed, 0.75) : median * 1.1;

        int n = trimmed.size();
        String confidence = n >= 5 ? "High" : n >= MIN_COMPARABLES ? "Medium" : "Low";

        return new Estimate(
                Math.round(median * area),
                Math.round(median),
                Math.round(low * area),
                Math.round(high * area),
                n,
                confidence);
    }

    public void attach(Property p, List<Property> pool) {
        Estimate e = estimate(p, pool);
        if (e == null)
            return;
        p.setMarketPrice(e.marketPrice());
        p.setMarketRatePerSqFt(e.ratePerSqFt());
        p.setMarketRangeLow(e.rangeLow());
        p.setMarketRangeHigh(e.rangeHigh());
        p.setMarketComparables(e.comparables());
        p.setMarketConfidence(e.confidence());
    }

    public void attachAll(List<Property> targets, List<Property> pool) {
        for (Property p : targets) {
            attach(p, pool);
        }
    }

    private static List<Property> sameLocality(List<Property> list, Property target) {
        String loc = target.getLocality() == null ? "" : target.getLocality().trim();
        if (loc.isEmpty())
            return List.of();
        List<Property> out = new ArrayList<>();
        for (Property c : list) {
            if (c.getLocality() != null && c.getLocality().trim().equalsIgnoreCase(loc)) {
                out.add(c);
            }
        }
        return out;
    }

    private static List<Property> nearby(List<Property> list, Property target) {
        if (target.getLatitude() == null || target.getLongitude() == null)
            return List.of();
        List<Property> out = new ArrayList<>();
        for (Property c : list) {
            if (c.getLatitude() == null || c.getLongitude() == null)
                continue;
            double km = distanceKm(target.getLatitude(), target.getLongitude(),
                    c.getLatitude(), c.getLongitude());
            if (km <= NEARBY_KM)
                out.add(c);
        }
        return out;
    }

    private static List<Double> dropOutliers(List<Double> sorted) {
        if (sorted.size() < 5)
            return sorted;
        double q1 = percentile(sorted, 0.25);
        double q3 = percentile(sorted, 0.75);
        double iqr = q3 - q1;
        double lo = q1 - 1.5 * iqr;
        double hi = q3 + 1.5 * iqr;
        List<Double> kept = new ArrayList<>();
        for (double r : sorted) {
            if (r >= lo && r <= hi)
                kept.add(r);
        }
        return kept.isEmpty() ? sorted : kept;
    }

    private static double percentile(List<Double> sorted, double p) {
        if (sorted.size() == 1)
            return sorted.get(0);
        double pos = (sorted.size() - 1) * p;
        int lower = (int) Math.floor(pos);
        int upper = Math.min(lower + 1, sorted.size() - 1);
        return sorted.get(lower) + (sorted.get(upper) - sorted.get(lower)) * (pos - lower);
    }

    private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
