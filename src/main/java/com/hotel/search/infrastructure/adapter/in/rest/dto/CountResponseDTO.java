package com.hotel.search.infrastructure.adapter.in.rest.dto;

public record CountResponseDTO(
        String searchId,
        SearchSummaryDTO search,
        long count
) {}