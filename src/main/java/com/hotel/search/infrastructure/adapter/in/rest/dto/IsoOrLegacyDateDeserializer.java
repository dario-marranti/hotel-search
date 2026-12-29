package com.hotel.search.infrastructure.adapter.in.rest.dto;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class IsoOrLegacyDateDeserializer extends JsonDeserializer<LocalDate> {

    private static final Logger log = LoggerFactory.getLogger(IsoOrLegacyDateDeserializer.class);

    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter LEGACY_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    .withResolverStyle(ResolverStyle.STRICT);

    @Override
    public LocalDate deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String raw = parser.getValueAsString();
        if (raw == null || raw.isBlank()) {
            return null;
        }

        String value = raw.trim();

        try {
            return LocalDate.parse(value, ISO_FORMATTER);
        } catch (DateTimeParseException isoException) {
            try {
                LocalDate parsed = LocalDate.parse(value, LEGACY_FORMATTER);
                log.warn("Deprecated legacy date format received; migrate client to YYYY-MM-DD");
                return parsed;
            } catch (DateTimeParseException legacyException) {
                throw context.weirdStringException(
                        value,
                        LocalDate.class,
                        "Expected ISO-8601 date (YYYY-MM-DD) or legacy dd/MM/yyyy during transition"
                );
            }
        }
    }
}