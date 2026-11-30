package com.vantara.platform.iot.domain.model.valueobjects;

import java.util.Objects;

/**
 * Vital-sign parameters of a bovine age group. Only bovines are monitored.
 *
 * @param heartRate   pulse range in bpm
 * @param temperature temperature range in degrees Celsius
 */
public record VitalThresholds(VitalRange heartRate, VitalRange temperature) {
    public static final VitalThresholds ADULT_BOVINE = new VitalThresholds(
            new VitalRange(48, 84, 40, 110),
            new VitalRange(38.0, 39.5, 37.5, 40.5));

    public static final VitalThresholds CALF_BOVINE = new VitalThresholds(
            new VitalRange(70, 120, 55, 140),
            new VitalRange(38.5, 39.5, 38.0, 40.5));

    public VitalThresholds {
        Objects.requireNonNull(heartRate, "Heart rate range cannot be null");
        Objects.requireNonNull(temperature, "Temperature range cannot be null");
    }

    public static VitalThresholds forAgeGroup(AgeGroup ageGroup) {
        return ageGroup == AgeGroup.CALF ? CALF_BOVINE : ADULT_BOVINE;
    }

    public VitalRange rangeOf(VitalSign vitalSign) {
        return switch (vitalSign) {
            case HEART_RATE -> heartRate;
            case TEMPERATURE -> temperature;
        };
    }
}
