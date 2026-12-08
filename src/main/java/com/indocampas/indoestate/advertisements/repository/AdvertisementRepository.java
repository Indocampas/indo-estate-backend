package com.indocampas.indoestate.advertisements.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.indocampas.indoestate.advertisements.model.Advertisement;

public interface AdvertisementRepository extends MongoRepository<Advertisement, String> {
    List<Advertisement> findByActiveTrueAndTargetAudienceInOrderByCreatedAtDesc(List<String> audiences);

    List<Advertisement> findAllByOrderByCreatedAtDesc();
}
