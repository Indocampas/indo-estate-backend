package com.indocampas.indoestate.properties.repository;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.indocampas.indoestate.properties.model.Property;

public interface PropertyRepository extends MongoRepository<Property, String> {
    List<Property> findByStatusInOrderByCreatedAtDesc(List<String> statuses);
    List<Property> findBySellerEmailOrderByCreatedAtDesc(String sellerEmail);
    long countByStatus(String status);
}
