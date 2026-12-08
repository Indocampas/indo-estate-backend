package com.indocampas.indoestate.favourites;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Document(collection = "favourites")
@CompoundIndex(name = "user_property", def = "{'userEmail': 1, 'propertyId': 1}", unique = true)
@Getter
@Setter
@NoArgsConstructor
public class Favourite {
    @Id
    private String id;
    private String userEmail;
    private String propertyId;
    private Instant createdAt;
}
