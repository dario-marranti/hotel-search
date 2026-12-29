package com.hotel.search.infrastructure.adapter.in.rest.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;
import java.util.List;

public record SearchSummaryDTO(
        String hotelId,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
        LocalDate checkIn,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
        LocalDate checkOut,
        List<Integer> ages
) {
    public SearchSummaryDTO {
        ages = (ages != null) ? List.copyOf(ages) : List.of();
    }
}