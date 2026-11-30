package com.vantara.platform.iot.domain.model.valueobjects;

import java.time.Instant;
import java.util.Objects;

/**
 * One live sample of a collar. It is evaluated and buffered in memory, never persisted.
 *
 * @param animalId    animal wearing the collar
 * @param heartRate   pulse
 * @param temperature body temperature
 * @param recordedAt  instant of the sample (UTC)
 */
public record VitalReading(AnimalId animalId, HeartRate heartRate, BodyTemperature temperature, Instant recordedAt) {
    public VitalReading {
        Objects.requireNonNull(animalId, "Animal id cannot be null");
        Objects.requireNonNull(heartRate, "Heart rate cannot be null");
        Objects.requireNonNull(temperature, "Body temperature cannot be null");
        Objects.requireNonNull(recordedAt, "Recorded instant cannot be null");
    }

    /**
     * @return the value of the given vital sign in this reading
     */
    public double valueOf(VitalSign vitalSign) {
        return switch (vitalSign) {
            case HEART_RATE -> heartRate.beatsPerMinute();
            case TEMPERATURE -> temperature.celsius();
        };
    }
}
