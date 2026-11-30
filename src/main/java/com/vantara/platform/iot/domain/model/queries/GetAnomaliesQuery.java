package com.vantara.platform.iot.domain.model.queries;

import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.AnomalySeverity;
import com.vantara.platform.iot.domain.model.valueobjects.IotViewer;

import java.time.Instant;
import java.util.Objects;

/**
 * Anomaly episodes of the animals visible to the viewer, newest first.
 *
 * @param viewer   rancher or veterinarian
 * @param animalId only this animal, or {@code null} for all visible animals
 * @param from     detected at or after, or {@code null}
 * @param to       detected at or before, or {@code null}
 * @param severity only this severity, or {@code null}
 */
public record GetAnomaliesQuery(IotViewer viewer, AnimalId animalId, Instant from, Instant to, AnomalySeverity severity) {
    public GetAnomaliesQuery {
        Objects.requireNonNull(viewer, "Viewer cannot be null");
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("The start of the range cannot be after its end");
        }
    }
}
