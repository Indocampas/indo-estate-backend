// package com.indocampas.indoestate.seller.controller;

// import java.util.LinkedHashMap;
// import java.util.List;
// import java.util.Map;

// import org.springframework.security.core.annotation.AuthenticationPrincipal;
// import org.springframework.security.oauth2.jwt.Jwt;
// import org.springframework.web.bind.annotation.GetMapping;
// import org.springframework.web.bind.annotation.RequestMapping;
// import org.springframework.web.bind.annotation.RestController;

// import com.indocampas.indoestate.properties.model.Property;
// import com.indocampas.indoestate.properties.repository.PropertyRepository;

// @RestController
// @RequestMapping("/api/v1/seller")
// public class SellerController {

//     private final PropertyRepository properties;

//     public SellerController(PropertyRepository properties) {
//         this.properties = properties;
//     }

//     @GetMapping("/summary")
//     public Map<String, Object> summary(@AuthenticationPrincipal Jwt jwt) {
//         List<Property> mine = properties.findBySellerEmailOrderByCreatedAtDesc(jwt.getSubject());
//         Map<String, Object> m = new LinkedHashMap<>();
//         m.put("listings", mine.size());
//         m.put("published", mine.stream()
//                 .filter(p -> "PUBLISHED".equals(p.getStatus()) || "VERIFIED".equals(p.getStatus())).count());
//         m.put("inReview", mine.stream().filter(p -> List.of("PENDING_VERIFICATION", "NEEDS_INFORMATION")
//                 .contains(p.getStatus())).count());
//         m.put("views", mine.stream().mapToLong(Property::getViews).sum());
//         return m;
//     }
// }
package com.indocampas.indoestate.seller.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.indocampas.indoestate.properties.model.Property;
import com.indocampas.indoestate.properties.repository.PropertyRepository;

@RestController
@RequestMapping("/api/v1/seller")
public class SellerController {

    private final PropertyRepository properties;

    public SellerController(PropertyRepository properties) {
        this.properties = properties;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary(@AuthenticationPrincipal Jwt jwt) {
        List<Property> mine = properties.findBySellerEmailOrderByCreatedAtDesc(jwt.getSubject());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("listings", mine.size());
        m.put("published", mine.stream()
                .filter(p -> "PUBLISHED".equals(p.getStatus()) || "VERIFIED".equals(p.getStatus())).count());
        m.put("inReview", mine.stream().filter(p -> List.of("PENDING_VERIFICATION", "NEEDS_INFORMATION")
                .contains(p.getStatus())).count());
        m.put("views", mine.stream().mapToLong(Property::getViews).sum());
        return m;
    }
}
