package com.hotel.search.infrastructure.adapter.out.kafka.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotel.search.application.port.out.SearchRepository;
import com.hotel.search.domain.model.Search;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class KafkaSearchConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaSearchConsumer.class);

    private final SearchRepository searchRepository;
    private final ObjectMapper objectMapper;

    public KafkaSearchConsumer(SearchRepository searchRepository,
                               ObjectMapper objectMapper) {
        this.searchRepository = searchRepository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = "${hotel.search.kafka.topic:hotel_availability_searches}",
            groupId = "${spring.kafka.consumer.group-id:hotel-search-group}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(String message) {
        final Search search;
        try {
            search = objectMapper.readValue(message, Search.class);
        } catch (JsonProcessingException e) {
            int payloadLength = message != null ? message.length() : 0;
            log.error("Failed to deserialise Kafka message (poison). payloadLength={}", payloadLength, e);
            throw new IllegalArgumentException("Invalid search event payload", e);
        }

        try {
            searchRepository.save(search);
            log.info("Persisted search event for searchId={}", search.searchId());
        } catch (DataIntegrityViolationException e) {
            if (isDuplicateSearchId(search, e)) {
                log.warn("Duplicate search_id ignored (idempotent consume). searchId={}", search.searchId());
                return;
            }
            throw e;
        }
    }

    private boolean isDuplicateSearchId(Search search, DataIntegrityViolationException ex) {
        if (search == null || search.searchId() == null) {
            return false;
        }
        Throwable cause = ex.getMostSpecificCause();
        String msg = cause.getMessage();
        if (msg == null) {
            msg = ex.getMessage();
        }
        return msg != null && msg.contains("uq_hotel_search_search_id");
    }
}