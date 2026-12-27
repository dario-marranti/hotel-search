package com.hotel.search.infrastructure.adapter.in.rest.controller;

import com.hotel.search.domain.exception.SearchDomainException;
import com.hotel.search.domain.exception.SearchNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void shouldAccumulateMultipleErrorsForSameFieldWithoutTruncatingIndex() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "searchRequestDTO");
        bindingResult.addError(new FieldError("searchRequestDTO", "ages[0]", -1, false, null, null, "must be >= 0"));
        bindingResult.addError(new FieldError("searchRequestDTO", "ages[0]", -5, false, null, null, "out of range"));
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, bindingResult);

        ResponseEntity<ProblemDetail> response = handler.handleValidationExceptions(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Validation failed", response.getBody().getTitle());

        @SuppressWarnings("unchecked")
        Map<String, List<String>> errors =
                (Map<String, List<String>>) response.getBody().getProperties().get("errors");
        assertNotNull(errors);
        assertEquals(2, errors.get("ages[0]").size());
        assertTrue(errors.get("ages[0]").get(0).contains("must be >= 0"));
        assertTrue(errors.get("ages[0]").get(1).contains("out of range"));
    }

    @Test
    void shouldHandleConstraintViolation() {
        @SuppressWarnings("unchecked")
        ConstraintViolation<Object> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("search.hotelId");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("must not be blank");

        ConstraintViolationException ex = new ConstraintViolationException(Set.of(violation));

        ResponseEntity<ProblemDetail> response = handler.handleConstraintViolation(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("search.hotelId: must not be blank", response.getBody().getDetail());
    }

    @Test
    void shouldHandleSearchNotFoundWithEventualConsistencyCode() {
        ResponseEntity<ProblemDetail> response =
                handler.handleSearchNotFound(new SearchNotFoundException("Search abc-123 not found"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("SEARCH_NOT_FOUND", response.getBody().getProperties().get("code"));
    }

    @Test
    void shouldHandleDomainExceptionAsUnprocessableEntity() {
        ResponseEntity<ProblemDetail> response =
                handler.handleDomainException(new SearchDomainException("checkOut must be after checkIn"));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.getStatusCode());
        assertEquals("DOMAIN_VALIDATION", response.getBody().getProperties().get("code"));
    }

    @Test
    void shouldHandleIllegalArgumentAsBadRequest() {
        ResponseEntity<ProblemDetail> response =
                handler.handleIllegalArgument(new IllegalArgumentException("Invalid argument value"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid argument value", response.getBody().getDetail());
    }

    @Test
    void shouldHandleMalformedJsonRequest() {
        HttpMessageNotReadableException ex =
                new HttpMessageNotReadableException("Unexpected character", mock(HttpInputMessage.class));

        ResponseEntity<ProblemDetail> response = handler.handleNotReadable(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Malformed JSON request body", response.getBody().getDetail());
    }

    @Test
    void shouldMaskInternalDetailsOnUnexpectedException() {
        ResponseEntity<ProblemDetail> response =
                handler.handleUnexpected(new RuntimeException("jdbc:postgresql://secret-host/db"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("Unexpected internal error", response.getBody().getDetail());
        assertFalse(response.getBody().getDetail().contains("secret-host"));
    }
}