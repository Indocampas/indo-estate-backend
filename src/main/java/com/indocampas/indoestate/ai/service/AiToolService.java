// package com.indocampas.indoestate.ai.service;

// import java.time.Instant;
// import java.util.ArrayList;
// import java.util.Comparator;
// import java.util.LinkedHashMap;
// import java.util.List;
// import java.util.Locale;
// import java.util.Map;
// import java.util.Optional;
// import java.util.Set;

// import org.slf4j.Logger;
// import org.slf4j.LoggerFactory;
// import org.springframework.stereotype.Service;

// import com.fasterxml.jackson.core.JsonProcessingException;
// import com.fasterxml.jackson.databind.JsonNode;
// import com.fasterxml.jackson.databind.ObjectMapper;
// import com.indocampas.indoestate.ai.service.AiProviderClient.ToolCall;
// import com.indocampas.indoestate.ai.service.AiProviderClient.ToolSpec;
// import com.indocampas.indoestate.ai.config.AiProperties;
// import com.indocampas.indoestate.ai.dto.ActionView;
// import com.indocampas.indoestate.ai.dto.PropertyCardView;
// import com.indocampas.indoestate.properties.model.Property;
// import com.indocampas.indoestate.properties.repository.PropertyRepository;
// import com.indocampas.indoestate.properties.service.MarketPriceService;
// import com.indocampas.indoestate.workflows.model.WorkflowRecord;
// import com.indocampas.indoestate.workflows.repository.WorkflowRecordRepository;

// @Service
// public class AiToolService {

//     private static final Logger log = LoggerFactory.getLogger(AiToolService.class);

//     public static final String SEARCH_PROPERTIES = "search_properties";
//     public static final String GET_PROPERTY = "get_property";
//     public static final String MY_LISTINGS = "get_my_listings";
//     public static final String MY_ACTIVITY = "get_my_activity";
//     public static final String SUGGEST_ADMIN = "suggest_admin_support";
//     public static final String SUGGEST_ACTION = "suggest_action";

//     static final List<String> CATEGORIES = List.of("agriculturalLand", "housesVillas", "apartmentsFlats",
//             "residentialPlots", "commercial", "industrial");

//     private static final Set<String> BUYER_ACTIONS = Set.of("OPEN_PROPERTY", "REQUEST_SITE_VISIT", "SEND_ENQUIRY",
//             "OPEN_EXPLORE", "OPEN_MAP", "OPEN_MY_BOOKINGS", "OPEN_LOAN_SUPPORT", "OPEN_NOTIFICATIONS");
//     private static final Set<String> SELLER_ACTIONS = Set.of("OPEN_ADD_PROPERTY", "OPEN_MY_LISTINGS",
//             "OPEN_MARK_BOUNDARY", "OPEN_NOTIFICATIONS");
//     private static final Set<String> PROPERTY_ACTIONS = Set.of("OPEN_PROPERTY", "REQUEST_SITE_VISIT", "SEND_ENQUIRY");

//     private static final int MAX_TOOL_JSON = 8000;
//     private static final int MAX_ACTIONS = 3;
//     private static final int MAX_CARDS = 6;

//     public static class Outcome {
//         private final List<ActionView> actions = new ArrayList<>();
//         private final List<PropertyCardView> cards = new ArrayList<>();
//         private String supportReason;

//         public List<ActionView> actions() {
//             return actions;
//         }

//         public List<PropertyCardView> cards() {
//             return cards;
//         }

//         void addCard(PropertyCardView card) {
//             if (cards.size() >= MAX_CARDS || cards.stream().anyMatch(c -> c.id().equals(card.id()))) {
//                 return;
//             }
//             cards.add(card);
//         }

//         public String supportReason() {
//             return supportReason;
//         }

//         public boolean needsAdminSupport() {
//             return supportReason != null;
//         }
//     }

//     public record PropertyCard(
//             String id,
//             String title,
//             String category,
//             String locality,
//             double areaSqFt,
//             long askingPrice,
//             Long askingPricePerSqFt,
//             boolean reviewedByIndoEstate,
//             Double distanceKm,
//             Long aiEstimatedMarketValue,
//             Long aiEstimateLow,
//             Long aiEstimateHigh,
//             Integer similarListingsUsed,
//             String estimateConfidence) {
//     }

//     public record PropertyDetail(PropertyCard property, String description, int photoCount) {
//     }

//     public record ListingStatus(String id, String title, String category, String locality, double areaSqFt,
//             long askingPrice, String status, String teamRemarks, Instant updatedAt) {
//     }

//     public record ActivityItem(String type, String propertyTitle, String status, String visitDate, Long offerAmount,
//             String teamRemarks, Instant createdAt) {
//     }

//     private final PropertyRepository properties;
//     private final MarketPriceService market;
//     private final WorkflowRecordRepository workflow;
//     private final AiMessageSanitizer sanitizer;
//     private final AiProperties config;
//     private final ObjectMapper mapper;

//     public AiToolService(PropertyRepository properties, MarketPriceService market, WorkflowRecordRepository workflow,
//             AiMessageSanitizer sanitizer, AiProperties config, ObjectMapper mapper) {
//         this.properties = properties;
//         this.market = market;
//         this.workflow = workflow;
//         this.sanitizer = sanitizer;
//         this.config = config;
//         this.mapper = mapper;
//     }

//     public List<ToolSpec> specsFor(String mode) {
//         boolean seller = "SELLER".equals(mode);
//         List<ToolSpec> specs = new ArrayList<>();

//         Map<String, Object> search = new LinkedHashMap<>();
//         search.put("locality", prop("string", "Place, area, village or city name the user mentioned."));
//         Map<String, Object> category = prop("string", "Property type.");
//         category.put("enum", CATEGORIES);
//         search.put("category", category);
//         search.put("min_price", prop("integer", "Minimum asking price in rupees."));
//         search.put("max_price", prop("integer", "Maximum asking price in rupees (the user's budget)."));
//         search.put("min_area_sqft", prop("number", "Minimum area in square feet."));
//         search.put("max_area_sqft", prop("number", "Maximum area in square feet."));
//         search.put("near_latitude", prop("number", "Only when the user gave coordinates."));
//         search.put("near_longitude", prop("number", "Only when the user gave coordinates."));
//         search.put("radius_km", prop("number", "Search radius in km when coordinates are given (default 25)."));
//         search.put("limit", prop("integer", "How many results (1-" + config.getMaxToolResults() + ")."));
//         specs.add(new ToolSpec(SEARCH_PROPERTIES,
//                 "Search the live Indo Estate listings that are on sale. Returns real listings only. Money is in rupees; "
//                         + "aiEstimatedMarketValue is an automatic estimate, not an official valuation.",
//                 object(search)));

//         Map<String, Object> get = new LinkedHashMap<>();
//         get.put("property_id", prop("string", "The id of a listing returned by search_properties."));
//         specs.add(new ToolSpec(GET_PROPERTY, "Get the details of one live listing by id.", object(get)));

//         if (seller) {
//             specs.add(new ToolSpec(MY_LISTINGS,
//                     "List the signed-in seller's own listings with their review status and the team's remarks.",
//                     object(new LinkedHashMap<>())));
//         } else {
//             specs.add(new ToolSpec(MY_ACTIVITY,
//                     "List the signed-in buyer's own recent enquiries, site visit requests and offers with their status.",
//                     object(new LinkedHashMap<>())));
//         }

//         Map<String, Object> support = new LinkedHashMap<>();
//         support.put("reason", prop("string", "One short sentence: why a human Admin is needed."));
//         specs.add(new ToolSpec(SUGGEST_ADMIN,
//                 "Offer the user a button to create a support request for the Admin team. This does NOT create "
//                         + "anything; only the user can.",
//                 object(support)));

//         Map<String, Object> action = new LinkedHashMap<>();
//         Map<String, Object> type = prop("string", "What the button should do.");
//         type.put("enum", new ArrayList<>(seller ? sorted(SELLER_ACTIONS) : sorted(BUYER_ACTIONS)));
//         action.put("type", type);
//         action.put("property_id", prop("string", "Required for OPEN_PROPERTY, REQUEST_SITE_VISIT and SEND_ENQUIRY."));
//         specs.add(new ToolSpec(SUGGEST_ACTION,
//                 "Show the user a button that opens a screen in the app. Nothing is submitted automatically.",
//                 object(action)));
//         return specs;
//     }

//     public String execute(AiPrincipal user, ToolCall call, Outcome outcome) {
//         JsonNode args = parse(call.arguments());
//         try {
//             return switch (call.name()) {
//                 case SEARCH_PROPERTIES -> json(search(args, outcome));
//                 case GET_PROPERTY -> getProperty(args, outcome);
//                 case MY_LISTINGS -> "SELLER".equals(user.mode()) ? json(myListings(user)) : notAvailable();
//                 case MY_ACTIVITY -> "BUYER".equals(user.mode()) ? json(myActivity(user)) : notAvailable();
//                 case SUGGEST_ADMIN -> suggestAdmin(args, outcome);
//                 case SUGGEST_ACTION -> suggestAction(user, args, outcome);
//                 default -> notAvailable();
//             };
//         } catch (RuntimeException e) {
//             log.warn("AI tool {} failed: {}", call.name(), e.getClass().getSimpleName());
//             return "{\"error\":\"This lookup failed. Tell the user you could not check it right now.\"}";
//         }
//     }

//     private Map<String, Object> search(JsonNode args, Outcome outcome) {
//         String locality = text(args, "locality");
//         String category = text(args, "category");
//         Long minPrice = longArg(args, "min_price");
//         Long maxPrice = longArg(args, "max_price");
//         Double minArea = doubleArg(args, "min_area_sqft");
//         Double maxArea = doubleArg(args, "max_area_sqft");
//         Double lat = doubleArg(args, "near_latitude");
//         Double lng = doubleArg(args, "near_longitude");
//         double radius = Math.max(1,
//                 Math.min(doubleArg(args, "radius_km") == null ? 25 : doubleArg(args, "radius_km"), 500));
//         boolean geo = lat != null && lng != null && lat >= -90 && lat <= 90 && lng >= -180 && lng <= 180;
//         int limit = (int) Math.max(1, Math.min(longArg(args, "limit") == null ? 5 : longArg(args, "limit"),
//                 config.getMaxToolResults()));

//         List<String> tokens = tokens(locality);
//         List<Property> pool = market.livePool();
//         List<Object[]> hits = new ArrayList<>(); // {Property, Double distance|null}

//         for (Property p : pool) {
//             if (category != null && !category.equals(p.getCategory()))
//                 continue;
//             if (minPrice != null && p.getAskingPrice() < minPrice)
//                 continue;
//             if (maxPrice != null && p.getAskingPrice() > maxPrice)
//                 continue;
//             if (minArea != null && p.getAreaSqFt() < minArea)
//                 continue;
//             if (maxArea != null && p.getAreaSqFt() > maxArea)
//                 continue;
//             if (!tokens.isEmpty()) {
//                 String hay = ((p.getLocality() == null ? "" : p.getLocality()) + " "
//                         + (p.getTitle() == null ? "" : p.getTitle())).toLowerCase(Locale.ROOT);
//                 if (tokens.stream().noneMatch(hay::contains))
//                     continue;
//             }
//             Double dist = null;
//             if (geo) {
//                 if (!hasCoordinates(p))
//                     continue;
//                 dist = distanceKm(lat, lng, p.getLatitude(), p.getLongitude());
//                 if (dist > radius)
//                     continue;
//             }
//             hits.add(new Object[] { p, dist });
//         }
//         if (geo) {
//             hits.sort(Comparator.comparingDouble(h -> (Double) h[1]));
//         }

//         List<PropertyCard> cards = new ArrayList<>();
//         for (Object[] h : hits.subList(0, Math.min(limit, hits.size()))) {
//             PropertyCard c = card((Property) h[0], (Double) h[1], pool);
//             cards.add(c);
//             outcome.addCard(cardView((Property) h[0], c));
//         }
//         Map<String, Object> out = new LinkedHashMap<>();
//         out.put("totalMatching", hits.size());
//         out.put("returned", cards.size());
//         out.put("results", cards);
//         return out;
//     }

//     private String getProperty(JsonNode args, Outcome outcome) {
//         String id = text(args, "property_id");
//         Optional<Property> found = id == null ? Optional.empty() : properties.findById(id);
//         if (found.isEmpty() || !MarketPriceService.isLive(found.get())) {
//             return "{\"error\":\"That property was not found or is not on sale.\"}";
//         }
//         Property p = found.get();
//         String description = p.getDescription() == null ? "" : sanitizer.clean(p.getDescription(), 700);
//         int photos = p.getImageUrls() == null ? 0 : p.getImageUrls().size();
//         PropertyCard c = card(p, null, market.livePool());
//         outcome.addCard(cardView(p, c));
//         return json(new PropertyDetail(c, description, photos));
//     }

//     private Map<String, Object> myListings(AiPrincipal user) {
//         List<ListingStatus> rows = new ArrayList<>();
//         for (Property p : properties.findBySellerEmailOrderByCreatedAtDesc(user.email())) {
//             if (rows.size() >= 10)
//                 break;
//             String remarks = p.getAdminRemarks() == null ? "" : sanitizer.clean(p.getAdminRemarks(), 300);
//             rows.add(new ListingStatus(p.getId(), p.getTitle(), p.getCategory(), p.getLocality(), p.getAreaSqFt(),
//                     p.getAskingPrice(), p.getStatus(), remarks, p.getUpdatedAt()));
//         }
//         Map<String, Object> out = new LinkedHashMap<>();
//         out.put("count", rows.size());
//         out.put("listings", rows);
//         return out;
//     }

//     private Map<String, Object> myActivity(AiPrincipal user) {
//         List<ActivityItem> rows = new ArrayList<>();
//         for (String kind : List.of("ENQUIRY", "SITE_VISIT", "PURCHASE")) {
//             int n = 0;
//             for (WorkflowRecord r : workflow.findByKindAndUserEmailOrderByCreatedAtDesc(kind, user.email())) {
//                 if (n++ >= 5)
//                     break;
//                 String remarks = r.getAdminRemarks() == null ? "" : sanitizer.clean(r.getAdminRemarks(), 200);
//                 rows.add(new ActivityItem(kind, r.getPropertyTitle(), r.getStatus(),
//                         r.getRequestedDate() == null ? null : r.getRequestedDate().toString(),
//                         "PURCHASE".equals(kind) ? r.getAmount() : null, remarks, r.getCreatedAt()));
//             }
//         }
//         Map<String, Object> out = new LinkedHashMap<>();
//         out.put("count", rows.size());
//         out.put("items", rows);
//         return out;
//     }

//     private String suggestAdmin(JsonNode args, Outcome outcome) {
//         String reason = sanitizer.clean(text(args, "reason") == null ? "" : text(args, "reason"), 200);
//         outcome.supportReason = reason.isBlank() ? "The assistant could not answer confidently." : reason;
//         return "{\"ok\":true,\"note\":\"The app will show a button so the user can create a support request. "
//                 + "Tell the user Admin help is needed and ask them to tap it. Do not say it was created.\"}";
//     }

//     private String suggestAction(AiPrincipal user, JsonNode args, Outcome outcome) {
//         String type = text(args, "type") == null ? "" : text(args, "type").toUpperCase(Locale.ROOT);
//         Set<String> allowed = "SELLER".equals(user.mode()) ? SELLER_ACTIONS : BUYER_ACTIONS;
//         if (!allowed.contains(type)) {
//             return "{\"error\":\"That action is not available in the user's current mode.\"}";
//         }
//         String propertyId = null;
//         String propertyTitle = null;
//         if (PROPERTY_ACTIONS.contains(type)) {
//             String id = text(args, "property_id");
//             Optional<Property> p = id == null ? Optional.empty() : properties.findById(id);
//             if (p.isEmpty() || !MarketPriceService.isLive(p.get())) {
//                 return "{\"error\":\"That property was not found or is not on sale.\"}";
//             }
//             propertyId = p.get().getId();
//             propertyTitle = p.get().getTitle();
//         }
//         boolean duplicate = false;
//         for (ActionView a : outcome.actions) {
//             if (a.type().equals(type) && java.util.Objects.equals(a.propertyId(), propertyId)) {
//                 duplicate = true;
//             }
//         }
//         if (!duplicate && outcome.actions.size() < MAX_ACTIONS) {
//             outcome.actions.add(new ActionView(type, propertyId, propertyTitle));
//         }
//         return "{\"ok\":true,\"note\":\"A button was shown to the user. Nothing has been submitted.\"}";
//     }

//     private PropertyCardView cardView(Property p, PropertyCard c) {
//         List<String> photos = p.getImageUrls();
//         String image = photos == null || photos.isEmpty() ? null : photos.get(0);
//         boolean geo = hasCoordinates(p);
//         return new PropertyCardView(p.getId(), p.getTitle(), p.getCategory(), p.getLocality(), p.getAreaSqFt(),
//                 p.getAskingPrice(), image, photos == null ? 0 : photos.size(),
//                 geo ? p.getLatitude() : null, geo ? p.getLongitude() : null,
//                 "VERIFIED".equals(p.getStatus()), c.distanceKm(), c.aiEstimatedMarketValue());
//     }

//     private PropertyCard card(Property p, Double distance, List<Property> pool) {
//         MarketPriceService.Estimate e = market.estimate(p, pool);
//         Long perSqFt = p.getAreaSqFt() > 0 ? Math.round(p.getAskingPrice() / p.getAreaSqFt()) : null;
//         return new PropertyCard(p.getId(), p.getTitle(), p.getCategory(), p.getLocality(), p.getAreaSqFt(),
//                 p.getAskingPrice(), perSqFt, "VERIFIED".equals(p.getStatus()),
//                 distance == null ? null : Math.round(distance * 10.0) / 10.0,
//                 e == null ? null : e.marketPrice(), e == null ? null : e.rangeLow(), e == null ? null : e.rangeHigh(),
//                 e == null ? null : e.comparables(), e == null ? null : e.confidence());
//     }

//     private String json(Object value) {
//         try {
//             String s = mapper.writeValueAsString(value);
//             return s.length() <= MAX_TOOL_JSON ? s : s.substring(0, MAX_TOOL_JSON);
//         } catch (JsonProcessingException e) {
//             return "{\"error\":\"Could not read the result.\"}";
//         }
//     }

//     private static String notAvailable() {
//         return "{\"error\":\"This tool is not available.\"}";
//     }

//     private JsonNode parse(String arguments) {
//         try {
//             JsonNode n = mapper.readTree(arguments == null || arguments.isBlank() ? "{}" : arguments);
//             return n != null && n.isObject() ? n : mapper.createObjectNode();
//         } catch (JsonProcessingException e) {
//             return mapper.createObjectNode();
//         }
//     }

//     private static String text(JsonNode args, String field) {
//         JsonNode n = args.get(field);
//         if (n == null || n.isNull() || !n.isValueNode())
//             return null;
//         String s = n.asText("").strip();
//         return s.isEmpty() ? null : (s.length() > 200 ? s.substring(0, 200) : s);
//     }

//     private static Long longArg(JsonNode args, String field) {
//         JsonNode n = args.get(field);
//         return n != null && n.isNumber() ? n.asLong() : null;
//     }

//     private static Double doubleArg(JsonNode args, String field) {
//         JsonNode n = args.get(field);
//         return n != null && n.isNumber() ? n.asDouble() : null;
//     }

//     private static List<String> tokens(String locality) {
//         List<String> out = new ArrayList<>();
//         if (locality == null)
//             return out;
//         for (String t : locality.toLowerCase(Locale.ROOT).split("[\\s,]+")) {
//             if (t.length() >= 3)
//                 out.add(t);
//         }
//         return out;
//     }

//     private static boolean hasCoordinates(Property p) {
//         Double a = p.getLatitude();
//         Double b = p.getLongitude();
//         return a != null && b != null && !(a == 0.0 && b == 0.0);
//     }

//     private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
//         double dLat = Math.toRadians(lat2 - lat1);
//         double dLon = Math.toRadians(lon2 - lon1);
//         double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(lat1))
//                 * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
//         return 6371.0088 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
//     }

//     private static Map<String, Object> prop(String type, String description) {
//         Map<String, Object> m = new LinkedHashMap<>();
//         m.put("type", type);
//         m.put("description", description);
//         return m;
//     }

//     private static Map<String, Object> object(Map<String, Object> properties) {
//         Map<String, Object> schema = new LinkedHashMap<>();
//         schema.put("type", "object");
//         schema.put("properties", properties);
//         schema.put("additionalProperties", false);
//         return schema;
//     }

//     private static List<String> sorted(Set<String> set) {
//         return set.stream().sorted().toList();
//     }
// }

package com.indocampas.indoestate.ai.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.indocampas.indoestate.ai.service.AiProviderClient.ToolCall;
import com.indocampas.indoestate.ai.service.AiProviderClient.ToolSpec;
import com.indocampas.indoestate.ai.config.AiProperties;
import com.indocampas.indoestate.ai.dto.ActionView;
import com.indocampas.indoestate.ai.dto.PropertyCardView;
import com.indocampas.indoestate.properties.model.Property;
import com.indocampas.indoestate.properties.repository.PropertyRepository;
import com.indocampas.indoestate.properties.service.MarketPriceService;
import com.indocampas.indoestate.workflows.model.WorkflowRecord;
import com.indocampas.indoestate.workflows.repository.WorkflowRecordRepository;

@Service
public class AiToolService {

    private static final Logger log = LoggerFactory.getLogger(AiToolService.class);

    public static final String SEARCH_PROPERTIES = "search_properties";
    public static final String GET_PROPERTY = "get_property";
    public static final String MY_LISTINGS = "get_my_listings";
    public static final String MY_ACTIVITY = "get_my_activity";
    public static final String SUGGEST_ADMIN = "suggest_admin_support";
    public static final String SUGGEST_ACTION = "suggest_action";

    static final List<String> CATEGORIES = List.of("agriculturalLand", "housesVillas", "apartmentsFlats",
            "residentialPlots", "commercial", "industrial");

    private static final Set<String> BUYER_ACTIONS = Set.of("OPEN_PROPERTY", "REQUEST_SITE_VISIT", "SEND_ENQUIRY",
            "OPEN_EXPLORE", "OPEN_MAP", "OPEN_MY_BOOKINGS", "OPEN_LOAN_SUPPORT", "OPEN_NOTIFICATIONS");
    private static final Set<String> SELLER_ACTIONS = Set.of("OPEN_ADD_PROPERTY", "OPEN_MY_LISTINGS",
            "OPEN_MARK_BOUNDARY", "OPEN_NOTIFICATIONS");
    private static final Set<String> PROPERTY_ACTIONS = Set.of("OPEN_PROPERTY", "REQUEST_SITE_VISIT", "SEND_ENQUIRY");

    private static final int MAX_TOOL_JSON = 8000;
    private static final int MAX_ACTIONS = 3;
    private static final int MAX_CARDS = 6;

    public static class Outcome {
        private final List<ActionView> actions = new ArrayList<>();
        private final List<PropertyCardView> cards = new ArrayList<>();
        private String supportReason;

        public List<ActionView> actions() {
            return actions;
        }

        public List<PropertyCardView> cards() {
            return cards;
        }

        void addCard(PropertyCardView card) {
            if (cards.size() >= MAX_CARDS || cards.stream().anyMatch(c -> c.id().equals(card.id()))) {
                return;
            }
            cards.add(card);
        }

        public String supportReason() {
            return supportReason;
        }

        public boolean needsAdminSupport() {
            return supportReason != null;
        }
    }

    public record PropertyCard(
            String id,
            String title,
            String category,
            String listingType,
            String locality,
            double areaSqFt,
            long askingPrice,
            Long askingPricePerSqFt,
            boolean reviewedByIndoEstate,
            Double distanceKm,
            Long aiEstimatedMarketValue,
            Long aiEstimateLow,
            Long aiEstimateHigh,
            Integer similarListingsUsed,
            String estimateConfidence) {
    }

    public record PropertyDetail(PropertyCard property, String description, int photoCount) {
    }

    public record ListingStatus(String id, String title, String category, String listingType, String locality,
            double areaSqFt,
            long askingPrice, String status, String teamRemarks, Instant updatedAt) {
    }

    public record ActivityItem(String type, String propertyTitle, String status, String visitDate, Long offerAmount,
            String teamRemarks, Instant createdAt) {
    }

    private final PropertyRepository properties;
    private final MarketPriceService market;
    private final WorkflowRecordRepository workflow;
    private final AiMessageSanitizer sanitizer;
    private final AiProperties config;
    private final ObjectMapper mapper;

    public AiToolService(PropertyRepository properties, MarketPriceService market, WorkflowRecordRepository workflow,
            AiMessageSanitizer sanitizer, AiProperties config, ObjectMapper mapper) {
        this.properties = properties;
        this.market = market;
        this.workflow = workflow;
        this.sanitizer = sanitizer;
        this.config = config;
        this.mapper = mapper;
    }

    public List<ToolSpec> specsFor(String mode) {
        boolean seller = "SELLER".equals(mode);
        List<ToolSpec> specs = new ArrayList<>();

        Map<String, Object> search = new LinkedHashMap<>();
        search.put("locality", prop("string", "Place, area, village or city name the user mentioned."));
        Map<String, Object> category = prop("string", "Property type.");
        category.put("enum", CATEGORIES);
        search.put("category", category);
        Map<String, Object> listingType = prop("string",
                "SALE for properties to buy (default), RENT for properties to rent. For RENT the price is rupees per month.");
        listingType.put("enum", List.of("SALE", "RENT"));
        search.put("listing_type", listingType);
        search.put("min_price",
                prop("integer", "Minimum asking price in rupees (monthly rent when listing_type is RENT)."));
        search.put("max_price", prop("integer", "Maximum asking price in rupees (the user's budget)."));
        search.put("min_area_sqft", prop("number", "Minimum area in square feet."));
        search.put("max_area_sqft", prop("number", "Maximum area in square feet."));
        search.put("near_latitude", prop("number", "Only when the user gave coordinates."));
        search.put("near_longitude", prop("number", "Only when the user gave coordinates."));
        search.put("radius_km", prop("number", "Search radius in km when coordinates are given (default 25)."));
        search.put("limit", prop("integer", "How many results (1-" + config.getMaxToolResults() + ")."));
        specs.add(new ToolSpec(SEARCH_PROPERTIES,
                "Search the live Indo Estate listings (for sale or for rent). Returns real listings only. Money is in rupees; "
                        + "aiEstimatedMarketValue is an automatic estimate, not an official valuation.",
                object(search)));

        Map<String, Object> get = new LinkedHashMap<>();
        get.put("property_id", prop("string", "The id of a listing returned by search_properties."));
        specs.add(new ToolSpec(GET_PROPERTY, "Get the details of one live listing by id.", object(get)));

        if (seller) {
            specs.add(new ToolSpec(MY_LISTINGS,
                    "List the signed-in seller's own listings with their review status and the team's remarks.",
                    object(new LinkedHashMap<>())));
        } else {
            specs.add(new ToolSpec(MY_ACTIVITY,
                    "List the signed-in buyer's own recent enquiries, site visit requests and offers with their status.",
                    object(new LinkedHashMap<>())));
        }

        Map<String, Object> support = new LinkedHashMap<>();
        support.put("reason", prop("string", "One short sentence: why a human Admin is needed."));
        specs.add(new ToolSpec(SUGGEST_ADMIN,
                "Offer the user a button to create a support request for the Admin team. This does NOT create "
                        + "anything; only the user can.",
                object(support)));

        Map<String, Object> action = new LinkedHashMap<>();
        Map<String, Object> type = prop("string", "What the button should do.");
        type.put("enum", new ArrayList<>(seller ? sorted(SELLER_ACTIONS) : sorted(BUYER_ACTIONS)));
        action.put("type", type);
        action.put("property_id", prop("string", "Required for OPEN_PROPERTY, REQUEST_SITE_VISIT and SEND_ENQUIRY."));
        specs.add(new ToolSpec(SUGGEST_ACTION,
                "Show the user a button that opens a screen in the app. Nothing is submitted automatically.",
                object(action)));
        return specs;
    }

    public String execute(AiPrincipal user, ToolCall call, Outcome outcome) {
        JsonNode args = parse(call.arguments());
        try {
            return switch (call.name()) {
                case SEARCH_PROPERTIES -> json(search(args, outcome));
                case GET_PROPERTY -> getProperty(args, outcome);
                case MY_LISTINGS -> "SELLER".equals(user.mode()) ? json(myListings(user)) : notAvailable();
                case MY_ACTIVITY -> "BUYER".equals(user.mode()) ? json(myActivity(user)) : notAvailable();
                case SUGGEST_ADMIN -> suggestAdmin(args, outcome);
                case SUGGEST_ACTION -> suggestAction(user, args, outcome);
                default -> notAvailable();
            };
        } catch (RuntimeException e) {
            log.warn("AI tool {} failed: {}", call.name(), e.getClass().getSimpleName());
            return "{\"error\":\"This lookup failed. Tell the user you could not check it right now.\"}";
        }
    }

    private Map<String, Object> search(JsonNode args, Outcome outcome) {
        String locality = text(args, "locality");
        String category = text(args, "category");
        String listingType = "RENT".equalsIgnoreCase(text(args, "listing_type")) ? "RENT" : "SALE";
        Long minPrice = longArg(args, "min_price");
        Long maxPrice = longArg(args, "max_price");
        Double minArea = doubleArg(args, "min_area_sqft");
        Double maxArea = doubleArg(args, "max_area_sqft");
        Double lat = doubleArg(args, "near_latitude");
        Double lng = doubleArg(args, "near_longitude");
        double radius = Math.max(1,
                Math.min(doubleArg(args, "radius_km") == null ? 25 : doubleArg(args, "radius_km"), 500));
        boolean geo = lat != null && lng != null && lat >= -90 && lat <= 90 && lng >= -180 && lng <= 180;
        int limit = (int) Math.max(1, Math.min(longArg(args, "limit") == null ? 5 : longArg(args, "limit"),
                config.getMaxToolResults()));

        List<String> tokens = tokens(locality);
        List<Property> pool = market.livePool();
        List<Object[]> hits = new ArrayList<>();

        for (Property p : pool) {
            if (category != null && !category.equals(p.getCategory()))
                continue;
            if (!listingType.equals(p.getListingType()))
                continue;
            if (minPrice != null && p.getAskingPrice() < minPrice)
                continue;
            if (maxPrice != null && p.getAskingPrice() > maxPrice)
                continue;
            if (minArea != null && p.getAreaSqFt() < minArea)
                continue;
            if (maxArea != null && p.getAreaSqFt() > maxArea)
                continue;
            if (!tokens.isEmpty()) {
                String hay = ((p.getLocality() == null ? "" : p.getLocality()) + " "
                        + (p.getTitle() == null ? "" : p.getTitle())).toLowerCase(Locale.ROOT);
                if (tokens.stream().noneMatch(hay::contains))
                    continue;
            }
            Double dist = null;
            if (geo) {
                if (!hasCoordinates(p))
                    continue;
                dist = distanceKm(lat, lng, p.getLatitude(), p.getLongitude());
                if (dist > radius)
                    continue;
            }
            hits.add(new Object[] { p, dist });
        }
        if (geo) {
            hits.sort(Comparator.comparingDouble(h -> (Double) h[1]));
        }

        List<PropertyCard> cards = new ArrayList<>();
        for (Object[] h : hits.subList(0, Math.min(limit, hits.size()))) {
            PropertyCard c = card((Property) h[0], (Double) h[1], pool);
            cards.add(c);
            outcome.addCard(cardView((Property) h[0], c));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalMatching", hits.size());
        out.put("returned", cards.size());
        out.put("results", cards);
        return out;
    }

    private String getProperty(JsonNode args, Outcome outcome) {
        String id = text(args, "property_id");
        Optional<Property> found = id == null ? Optional.empty() : properties.findById(id);
        if (found.isEmpty() || !MarketPriceService.isLive(found.get())) {
            return "{\"error\":\"That property was not found or is not on sale.\"}";
        }
        Property p = found.get();
        String description = p.getDescription() == null ? "" : sanitizer.clean(p.getDescription(), 700);
        int photos = p.getImageUrls() == null ? 0 : p.getImageUrls().size();
        PropertyCard c = card(p, null, market.livePool());
        outcome.addCard(cardView(p, c));
        return json(new PropertyDetail(c, description, photos));
    }

    private Map<String, Object> myListings(AiPrincipal user) {
        List<ListingStatus> rows = new ArrayList<>();
        for (Property p : properties.findBySellerEmailOrderByCreatedAtDesc(user.email())) {
            if (rows.size() >= 10)
                break;
            String remarks = p.getAdminRemarks() == null ? "" : sanitizer.clean(p.getAdminRemarks(), 300);
            rows.add(new ListingStatus(p.getId(), p.getTitle(), p.getCategory(), p.getListingType(), p.getLocality(),
                    p.getAreaSqFt(),
                    p.getAskingPrice(), p.getStatus(), remarks, p.getUpdatedAt()));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("count", rows.size());
        out.put("listings", rows);
        return out;
    }

    private Map<String, Object> myActivity(AiPrincipal user) {
        List<ActivityItem> rows = new ArrayList<>();
        for (String kind : List.of("ENQUIRY", "SITE_VISIT", "PURCHASE")) {
            int n = 0;
            for (WorkflowRecord r : workflow.findByKindAndUserEmailOrderByCreatedAtDesc(kind, user.email())) {
                if (n++ >= 5)
                    break;
                String remarks = r.getAdminRemarks() == null ? "" : sanitizer.clean(r.getAdminRemarks(), 200);
                rows.add(new ActivityItem(kind, r.getPropertyTitle(), r.getStatus(),
                        r.getRequestedDate() == null ? null : r.getRequestedDate().toString(),
                        "PURCHASE".equals(kind) ? r.getAmount() : null, remarks, r.getCreatedAt()));
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("count", rows.size());
        out.put("items", rows);
        return out;
    }

    private String suggestAdmin(JsonNode args, Outcome outcome) {
        String reason = sanitizer.clean(text(args, "reason") == null ? "" : text(args, "reason"), 200);
        outcome.supportReason = reason.isBlank() ? "The assistant could not answer confidently." : reason;
        return "{\"ok\":true,\"note\":\"The app will show a button so the user can create a support request. "
                + "Tell the user Admin help is needed and ask them to tap it. Do not say it was created.\"}";
    }

    private String suggestAction(AiPrincipal user, JsonNode args, Outcome outcome) {
        String type = text(args, "type") == null ? "" : text(args, "type").toUpperCase(Locale.ROOT);
        Set<String> allowed = "SELLER".equals(user.mode()) ? SELLER_ACTIONS : BUYER_ACTIONS;
        if (!allowed.contains(type)) {
            return "{\"error\":\"That action is not available in the user's current mode.\"}";
        }
        String propertyId = null;
        String propertyTitle = null;
        if (PROPERTY_ACTIONS.contains(type)) {
            String id = text(args, "property_id");
            Optional<Property> p = id == null ? Optional.empty() : properties.findById(id);
            if (p.isEmpty() || !MarketPriceService.isLive(p.get())) {
                return "{\"error\":\"That property was not found or is not on sale.\"}";
            }
            propertyId = p.get().getId();
            propertyTitle = p.get().getTitle();
        }
        boolean duplicate = false;
        for (ActionView a : outcome.actions) {
            if (a.type().equals(type) && java.util.Objects.equals(a.propertyId(), propertyId)) {
                duplicate = true;
            }
        }
        if (!duplicate && outcome.actions.size() < MAX_ACTIONS) {
            outcome.actions.add(new ActionView(type, propertyId, propertyTitle));
        }
        return "{\"ok\":true,\"note\":\"A button was shown to the user. Nothing has been submitted.\"}";
    }

    private PropertyCardView cardView(Property p, PropertyCard c) {
        List<String> photos = p.getImageUrls();
        String image = photos == null || photos.isEmpty() ? null : photos.get(0);
        boolean geo = hasCoordinates(p);
        return new PropertyCardView(p.getId(), p.getTitle(), p.getCategory(), p.getListingType(), p.getLocality(),
                p.getAreaSqFt(),
                p.getAskingPrice(), image, photos == null ? 0 : photos.size(),
                geo ? p.getLatitude() : null, geo ? p.getLongitude() : null,
                "VERIFIED".equals(p.getStatus()), c.distanceKm(), c.aiEstimatedMarketValue());
    }

    private PropertyCard card(Property p, Double distance, List<Property> pool) {
        MarketPriceService.Estimate e = market.estimate(p, pool);
        Long perSqFt = p.getAreaSqFt() > 0 ? Math.round(p.getAskingPrice() / p.getAreaSqFt()) : null;
        return new PropertyCard(p.getId(), p.getTitle(), p.getCategory(), p.getListingType(), p.getLocality(),
                p.getAreaSqFt(),
                p.getAskingPrice(), perSqFt, "VERIFIED".equals(p.getStatus()),
                distance == null ? null : Math.round(distance * 10.0) / 10.0,
                e == null ? null : e.marketPrice(), e == null ? null : e.rangeLow(), e == null ? null : e.rangeHigh(),
                e == null ? null : e.comparables(), e == null ? null : e.confidence());
    }

    private String json(Object value) {
        try {
            String s = mapper.writeValueAsString(value);
            return s.length() <= MAX_TOOL_JSON ? s : s.substring(0, MAX_TOOL_JSON);
        } catch (JsonProcessingException e) {
            return "{\"error\":\"Could not read the result.\"}";
        }
    }

    private static String notAvailable() {
        return "{\"error\":\"This tool is not available.\"}";
    }

    private JsonNode parse(String arguments) {
        try {
            JsonNode n = mapper.readTree(arguments == null || arguments.isBlank() ? "{}" : arguments);
            return n != null && n.isObject() ? n : mapper.createObjectNode();
        } catch (JsonProcessingException e) {
            return mapper.createObjectNode();
        }
    }

    private static String text(JsonNode args, String field) {
        JsonNode n = args.get(field);
        if (n == null || n.isNull() || !n.isValueNode())
            return null;
        String s = n.asText("").strip();
        return s.isEmpty() ? null : (s.length() > 200 ? s.substring(0, 200) : s);
    }

    private static Long longArg(JsonNode args, String field) {
        JsonNode n = args.get(field);
        return n != null && n.isNumber() ? n.asLong() : null;
    }

    private static Double doubleArg(JsonNode args, String field) {
        JsonNode n = args.get(field);
        return n != null && n.isNumber() ? n.asDouble() : null;
    }

    private static List<String> tokens(String locality) {
        List<String> out = new ArrayList<>();
        if (locality == null)
            return out;
        for (String t : locality.toLowerCase(Locale.ROOT).split("[\\s,]+")) {
            if (t.length() >= 3)
                out.add(t);
        }
        return out;
    }

    private static boolean hasCoordinates(Property p) {
        Double a = p.getLatitude();
        Double b = p.getLongitude();
        return a != null && b != null && !(a == 0.0 && b == 0.0);
    }

    private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 6371.0088 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private static Map<String, Object> prop(String type, String description) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type);
        m.put("description", description);
        return m;
    }

    private static Map<String, Object> object(Map<String, Object> properties) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("additionalProperties", false);
        return schema;
    }

    private static List<String> sorted(Set<String> set) {
        return set.stream().sorted().toList();
    }
}
