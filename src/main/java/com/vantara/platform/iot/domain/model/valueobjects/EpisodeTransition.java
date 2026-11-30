package com.vantara.platform.iot.domain.model.valueobjects;

import java.util.Objects;

/**
 * Change in an anomaly episode produced by a reading.
 *
 * @param kind      opened, escalated or closed
 * @param animalId  affected animal
 * @param deviation for {@code OPENED} the worst confirming deviation; for {@code ESCALATED} the critical deviation;
 *                  for {@code CLOSED} the type, severity and peak of the episode
 */
public record EpisodeTransition(Kind kind, AnimalId animalId, Deviation deviation) {

    public enum Kind {
        OPENED,
        ESCALATED,
        CLOSED
    }

    public EpisodeTransition {
        Objects.requireNonNull(kind, "Transition kind cannot be null");
        Objects.requireNonNull(animalId, "Animal id cannot be null");
        Objects.requireNonNull(deviation, "Deviation cannot be null");
    }

    public VitalSign vitalSign() {
        return deviation.vitalSign();
    }
}
