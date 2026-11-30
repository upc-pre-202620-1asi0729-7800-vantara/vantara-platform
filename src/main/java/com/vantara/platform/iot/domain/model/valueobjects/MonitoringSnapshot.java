package com.vantara.platform.iot.domain.model.valueobjects;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Live state of every animal visible to a viewer plus the herd counters.
 *
 * @param summary     herd counters
 * @param animals     live vitals per animal
 * @param generatedAt instant of the snapshot
 */
public record MonitoringSnapshot(MonitoringSummary summary, List<AnimalVitals> animals, Instant generatedAt) {
    public MonitoringSnapshot {
        Objects.requireNonNull(summary, "Summary cannot be null");
        Objects.requireNonNull(generatedAt, "Generation instant cannot be null");
        animals = List.copyOf(animals);
    }
}
