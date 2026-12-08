package com.indocampas.indoestate.app_settings.repository;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.indocampas.indoestate.app_settings.dto.AppSettings;

public interface AppSettingsRepository extends MongoRepository<AppSettings, String> {
}
