package com.indocampas.indoestate.notice.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.indocampas.indoestate.notice.Notice;

public interface NoticeRepository extends MongoRepository<Notice, String> {

    List<Notice> findByPublishedTrueOrderByCreatedAtDesc();

    List<Notice> findAllByOrderByCreatedAtDesc();
}
