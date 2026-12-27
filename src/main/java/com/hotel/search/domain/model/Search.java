package com.hotel.search.domain.model;

import com.hotel.search.domain.exception.SearchDomainException;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record Search(
        String searchId,
        String hotelId,
        LocalDate checkIn,
        LocalDate checkOut,
        List<Integer> ages
) {
    public Search {
        if (hotelId == null || hotelId.isBlank()) {
            throw new SearchDomainException("hotelId must not be blank");
        }
        Objects.requireNonNull(checkIn, "checkIn must not be null");
        Objects.requireNonNull(checkOut, "checkOut must not be null");
        if (!checkOut.isAfter(checkIn)) {
            throw new SearchDomainException("checkOut must be after checkIn");
        }
        Objects.requireNonNull(ages, "ages must not be null");
        if (ages.isEmpty() || ages.stream().anyMatch(age -> age == null || age < 0)) {
            throw new SearchDomainException("ages must contain non-negative values");
        }
        ages = List.copyOf(ages);
    }
}