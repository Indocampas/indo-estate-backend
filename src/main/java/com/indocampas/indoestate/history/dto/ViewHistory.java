// package com.indocampas.indoestate.history.dto;

// import java.time.Instant;

// import org.springframework.data.annotation.Id;
// import org.springframework.data.mongodb.core.index.CompoundIndex;
// import org.springframework.data.mongodb.core.mapping.Document;

// import lombok.Getter;
// import lombok.NoArgsConstructor;
// import lombok.Setter;

// @Document(collection = "view_history")
// @CompoundIndex(name = "user_property", def = "{'userEmail': 1, 'propertyId': 1}", unique = true)
// @CompoundIndex(name = "user_viewed", def = "{'userEmail': 1, 'viewedAt': -1}")
// @Getter
// @Setter
// @NoArgsConstructor
// public class ViewHistory {
//     @Id
//     private String id;
//     private String userEmail;
//     private String propertyId;
//     private Instant firstViewedAt;
//     private Instant viewedAt;
//     private int viewCount;
// }

package com.indocampas.indoestate.history.dto;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Document(collection = "view_history")
@CompoundIndex(name = "user_property", def = "{'userEmail': 1, 'propertyId': 1}", unique = true)
@CompoundIndex(name = "user_viewed", def = "{'userEmail': 1, 'viewedAt': -1}")
@Getter
@Setter
@NoArgsConstructor
public class ViewHistory {
    @Id
    private String id;
    private String userEmail;
    private String propertyId;
    private Instant firstViewedAt;
    private Instant viewedAt;
    private int viewCount;

    private boolean adminHidden;
}
