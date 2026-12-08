package com.indocampas.indoestate.savedsearch.repository;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.indocampas.indoestate.savedsearch.model.AlertDelivery;

public interface AlertDeliveryRepository extends MongoRepository<AlertDelivery, String> {
}
