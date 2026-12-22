package com.hotel.search.domain.model;

import com.hotel.search.domain.exception.SearchDomainException;

import java.time.LocalDate;
import java.util.List;

public record Search(
        String searchId,
        String hotelId,
        LocalDate checkIn,
        LocalDate checkOut,
        List<Integer> ages
) {
    public Search {
        if (ages == null
                || ages.isEmpty()
                || ages.stream().anyMatch(age -> age == null || age < 0 || age > 120)) {
            throw new SearchDomainException(
                    "Domain Error: Invalid ages detected in search criteria (must be 0-120, at least one).");
        }

        // Align with REST validator: check-out must be strictly after check-in (same-day stays rejected).
        if (checkIn == null || checkOut == null || !checkIn.isBefore(checkOut)) {
            throw new SearchDomainException(
                    "Domain Error: Check-out must be strictly after check-in.");
        }
    }
}