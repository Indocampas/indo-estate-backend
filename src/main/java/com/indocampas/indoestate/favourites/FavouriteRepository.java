// package com.indocampas.indoestate.favourites;

// import java.util.List;

// import org.springframework.data.mongodb.repository.MongoRepository;

// public interface FavouriteRepository extends MongoRepository<Favourite, String> {

//     List<Favourite> findByUserEmailOrderByCreatedAtDesc(String userEmail);

//     boolean existsByUserEmailAndPropertyId(String userEmail, String propertyId);

//     void deleteByUserEmailAndPropertyId(String userEmail, String propertyId);

//     void deleteByPropertyId(String propertyId);

//     void deleteByUserEmail(String userEmail);
// }

package com.indocampas.indoestate.favourites;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface FavouriteRepository extends MongoRepository<Favourite, String> {

    List<Favourite> findByUserEmailOrderByCreatedAtDesc(String userEmail);

    boolean existsByUserEmailAndPropertyId(String userEmail, String propertyId);

    void deleteByUserEmailAndPropertyId(String userEmail, String propertyId);

    void deleteByPropertyId(String propertyId);

    List<Favourite> findByPropertyId(String propertyId);

    void deleteByUserEmail(String userEmail);
}
