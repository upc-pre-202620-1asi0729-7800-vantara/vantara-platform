package com.vantara.platform.iot.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * Anomaly episode. {@code value} is the most extreme value of the episode; {@code resolvedAt} is null while open.
 */
@Schema(description = "Anomaly episode")
public record AnomalyResource(
        Long id,
        String animalId,
        @Schema(allowableValues = {"HEART_RATE_HIGH", "HEART_RATE_LOW", "TEMPERATURE_HIGH", "TEMPERATURE_LOW"}) String type,
        @Schema(allowableValues = {"WARNING", "CRITICAL"}) String severity,
        double value,
        Instant detectedAt,
        @Schema(nullable = true) Instant resolvedAt
) {
}
