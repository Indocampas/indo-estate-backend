// package com.indocampas.indoestate.admin.controller;

// import java.util.ArrayList;
// import java.util.HashMap;
// import java.util.LinkedHashMap;
// import java.util.List;
// import java.util.Map;
// import java.util.stream.Collectors;

// import org.springframework.data.domain.PageRequest;
// import org.springframework.web.bind.annotation.GetMapping;
// import org.springframework.web.bind.annotation.RequestMapping;
// import org.springframework.web.bind.annotation.RestController;

// import com.indocampas.indoestate.favourites.Favourite;
// import com.indocampas.indoestate.favourites.FavouriteRepository;
// import com.indocampas.indoestate.history.dto.ViewHistory;
// import com.indocampas.indoestate.history.repository.ViewHistoryRepository;
// import com.indocampas.indoestate.properties.model.Property;
// import com.indocampas.indoestate.properties.repository.PropertyRepository;
// import com.indocampas.indoestate.users.model.User;
// import com.indocampas.indoestate.users.repository.UserRepository;

// @RestController
// @RequestMapping("/api/v1/admin")
// public class AdminEngagementController {

//     private static final int LIMIT = 1000;

//     private final FavouriteRepository favourites;
//     private final ViewHistoryRepository history;
//     private final PropertyRepository properties;
//     private final UserRepository users;

//     public AdminEngagementController(FavouriteRepository favourites, ViewHistoryRepository history,
//             PropertyRepository properties, UserRepository users) {
//         this.favourites = favourites;
//         this.history = history;
//         this.properties = properties;
//         this.users = users;
//     }

//     @GetMapping("/favourites")
//     public Map<String, Object> favourites() {
//         List<Favourite> rows = favourites.findAll(
//                 PageRequest.of(0, LIMIT, org.springframework.data.domain.Sort.by("createdAt").descending()))
//                 .getContent();
//         Map<String, Property> props = propertiesFor(rows.stream().map(Favourite::getPropertyId).toList());
//         Map<String, User> people = usersFor(rows.stream().map(Favourite::getUserEmail).toList());

//         List<Map<String, Object>> items = new ArrayList<>();
//         Map<String, Integer> perProperty = new HashMap<>();
//         for (Favourite f : rows) {
//             Map<String, Object> row = base(f.getUserEmail(), f.getPropertyId(), people, props);
//             row.put("id", f.getId());
//             row.put("createdAt", f.getCreatedAt());
//             items.add(row);
//             perProperty.merge(f.getPropertyId(), 1, Integer::sum);
//         }
//         return Map.of("total", favourites.count(), "items", items, "topProperties", top(perProperty, props));
//     }

//     @GetMapping("/history")
//     public Map<String, Object> history() {
//         List<ViewHistory> rows = history.findAllByOrderByViewedAtDesc(PageRequest.of(0, LIMIT));
//         Map<String, Property> props = propertiesFor(rows.stream().map(ViewHistory::getPropertyId).toList());
//         Map<String, User> people = usersFor(rows.stream().map(ViewHistory::getUserEmail).toList());

//         List<Map<String, Object>> items = new ArrayList<>();
//         Map<String, Integer> perProperty = new HashMap<>();
//         for (ViewHistory h : rows) {
//             Map<String, Object> row = base(h.getUserEmail(), h.getPropertyId(), people, props);
//             row.put("id", h.getId());
//             row.put("viewedAt", h.getViewedAt());
//             row.put("firstViewedAt", h.getFirstViewedAt());
//             row.put("viewCount", h.getViewCount());
//             items.add(row);
//             perProperty.merge(h.getPropertyId(), h.getViewCount(), Integer::sum);
//         }
//         return Map.of("total", history.count(), "items", items, "topProperties", top(perProperty, props));
//     }

//     private Map<String, Object> base(String email, String propertyId, Map<String, User> people,
//             Map<String, Property> props) {
//         Map<String, Object> row = new LinkedHashMap<>();
//         User u = people.get(email);
//         Property p = props.get(propertyId);
//         row.put("userEmail", email);
//         row.put("userName", u == null ? "" : u.getFullName());
//         row.put("userMobile", u == null ? "" : u.getMobile());
//         row.put("propertyId", propertyId);
//         row.put("propertyTitle", p == null ? "(property removed)" : p.getTitle());
//         row.put("category", p == null ? "" : p.getCategory());
//         row.put("listingType", p == null ? "" : p.getListingType());
//         row.put("locality", p == null ? "" : p.getLocality());
//         row.put("askingPrice", p == null ? 0L : p.getAskingPrice());
//         List<String> images = p == null ? null : p.getImageUrls();
//         row.put("imageUrl", images == null || images.isEmpty() ? "" : images.get(0));
//         return row;
//     }

//     private List<Map<String, Object>> top(Map<String, Integer> counts, Map<String, Property> props) {
//         return counts.entrySet().stream()
//                 .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
//                 .limit(10)
//                 .map(e -> {
//                     Property p = props.get(e.getKey());
//                     Map<String, Object> m = new LinkedHashMap<>();
//                     m.put("propertyId", e.getKey());
//                     m.put("propertyTitle", p == null ? "(property removed)" : p.getTitle());
//                     m.put("count", e.getValue());
//                     return m;
//                 }).toList();
//     }

//     private Map<String, Property> propertiesFor(List<String> ids) {
//         return properties.findAllById(ids.stream().distinct().toList()).stream()
//                 .collect(Collectors.toMap(Property::getId, p -> p, (a, b) -> a));
//     }

//     private Map<String, User> usersFor(List<String> emails) {
//         Map<String, User> map = new HashMap<>();
//         for (String email : emails.stream().distinct().toList()) {
//             users.findByEmail(email).ifPresent(u -> map.put(email, u));
//         }
//         return map;
//     }
// }

package com.indocampas.indoestate.admin.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.favourites.Favourite;
import com.indocampas.indoestate.favourites.FavouriteRepository;
import com.indocampas.indoestate.history.dto.ViewHistory;
import com.indocampas.indoestate.history.repository.ViewHistoryRepository;
import com.indocampas.indoestate.properties.model.Property;
import com.indocampas.indoestate.properties.repository.PropertyRepository;
import com.indocampas.indoestate.users.model.User;
import com.indocampas.indoestate.users.repository.UserRepository;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminEngagementController {

    private static final int LIMIT = 1000;

    private final FavouriteRepository favourites;
    private final ViewHistoryRepository history;
    private final PropertyRepository properties;
    private final UserRepository users;

    public AdminEngagementController(FavouriteRepository favourites, ViewHistoryRepository history,
            PropertyRepository properties, UserRepository users) {
        this.favourites = favourites;
        this.history = history;
        this.properties = properties;
        this.users = users;
    }

    @GetMapping("/favourites")
    public Map<String, Object> favourites() {
        List<Favourite> rows = favourites.findAll(
                PageRequest.of(0, LIMIT, org.springframework.data.domain.Sort.by("createdAt").descending()))
                .getContent();
        Map<String, Property> props = propertiesFor(rows.stream().map(Favourite::getPropertyId).toList());
        Map<String, User> people = usersFor(rows.stream().map(Favourite::getUserEmail).toList());

        List<Map<String, Object>> items = new ArrayList<>();
        Map<String, Integer> perProperty = new HashMap<>();
        for (Favourite f : rows) {
            Map<String, Object> row = base(f.getUserEmail(), f.getPropertyId(), people, props);
            row.put("id", f.getId());
            row.put("createdAt", f.getCreatedAt());
            items.add(row);
            perProperty.merge(f.getPropertyId(), 1, Integer::sum);
        }
        return Map.of("total", favourites.count(), "items", items, "topProperties", top(perProperty, props));
    }

    @GetMapping("/history")
    public Map<String, Object> history() {
        List<ViewHistory> rows = history.findAllVisibleToAdmin(PageRequest.of(0, LIMIT));
        Map<String, Property> props = propertiesFor(rows.stream().map(ViewHistory::getPropertyId).toList());
        Map<String, User> people = usersFor(rows.stream().map(ViewHistory::getUserEmail).toList());

        List<Map<String, Object>> items = new ArrayList<>();
        Map<String, Integer> perProperty = new HashMap<>();
        for (ViewHistory h : rows) {
            Map<String, Object> row = base(h.getUserEmail(), h.getPropertyId(), people, props);
            row.put("id", h.getId());
            row.put("viewedAt", h.getViewedAt());
            row.put("firstViewedAt", h.getFirstViewedAt());
            row.put("viewCount", h.getViewCount());
            items.add(row);
            perProperty.merge(h.getPropertyId(), h.getViewCount(), Integer::sum);
        }
        return Map.of("total", rows.size(), "items", items, "topProperties", top(perProperty, props));
    }

    @DeleteMapping("/history/{historyId}")
    public Map<String, Object> hideHistoryFromAdmin(@PathVariable String historyId) {
        ViewHistory entry = history.findById(historyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "History record not found."));
        entry.setAdminHidden(true);
        history.save(entry);
        return Map.of("hidden", true, "historyId", historyId);
    }

    private Map<String, Object> base(String email, String propertyId, Map<String, User> people,
            Map<String, Property> props) {
        Map<String, Object> row = new LinkedHashMap<>();
        User u = people.get(email);
        Property p = props.get(propertyId);
        row.put("userEmail", email);
        row.put("userName", u == null ? "" : u.getFullName());
        row.put("userMobile", u == null ? "" : u.getMobile());
        row.put("propertyId", propertyId);
        row.put("propertyTitle", p == null ? "(property removed)" : p.getTitle());
        row.put("category", p == null ? "" : p.getCategory());
        row.put("listingType", p == null ? "" : p.getListingType());
        row.put("locality", p == null ? "" : p.getLocality());
        row.put("askingPrice", p == null ? 0L : p.getAskingPrice());
        List<String> images = p == null ? null : p.getImageUrls();
        row.put("imageUrl", images == null || images.isEmpty() ? "" : images.get(0));
        return row;
    }

    private List<Map<String, Object>> top(Map<String, Integer> counts, Map<String, Property> props) {
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(10)
                .map(e -> {
                    Property p = props.get(e.getKey());
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("propertyId", e.getKey());
                    m.put("propertyTitle", p == null ? "(property removed)" : p.getTitle());
                    m.put("count", e.getValue());
                    List<String> images = p == null ? null : p.getImageUrls();
                    m.put("imageUrl", images == null || images.isEmpty() ? "" : images.get(0));
                    return m;
                }).toList();
    }

    private Map<String, Property> propertiesFor(List<String> ids) {
        return properties.findAllById(ids.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(Property::getId, p -> p, (a, b) -> a));
    }

    private Map<String, User> usersFor(List<String> emails) {
        Map<String, User> map = new HashMap<>();
        for (String email : emails.stream().distinct().toList()) {
            users.findByEmail(email).ifPresent(u -> map.put(email, u));
        }
        return map;
    }
}
