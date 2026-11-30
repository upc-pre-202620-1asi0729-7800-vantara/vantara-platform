package com.vantara.platform.iot.domain.model.valueobjects;

import com.vantara.platform.iot.domain.model.aggregates.IotAnomaly;
import com.vantara.platform.iot.domain.model.aggregates.IotDevice;

import java.util.List;
import java.util.Objects;

/**
 * Live vital signs of one animal as shown on the monitor and on the detail view.
 *
 * @param animal          the animal
 * @param device          its collar, or {@code null} when it never had one
 * @param telemetry       live connection data of the collar, or {@code null} without an active collar
 * @param latest          latest live reading, or {@code null}
 * @param status          resolved health state
 * @param ageGroup        age group that selected the thresholds
 * @param thresholds      thresholds applied
 * @param series          latest readings, oldest first (up to the buffer size)
 * @param recentAnomalies recent anomaly episodes, newest first (empty on the monitor)
 */
public record AnimalVitals(
        MonitoredAnimal animal,
        IotDevice device,
        DeviceTelemetry telemetry,
        VitalReading latest,
        VitalStatus status,
        AgeGroup ageGroup,
        VitalThresholds thresholds,
        List<VitalReading> series,
        List<IotAnomaly> recentAnomalies
) {
    public AnimalVitals {
        Objects.requireNonNull(animal, "Animal cannot be null");
        Objects.requireNonNull(status, "Status cannot be null");
        Objects.requireNonNull(ageGroup, "Age group cannot be null");
        Objects.requireNonNull(thresholds, "Thresholds cannot be null");
        series = List.copyOf(series);
        recentAnomalies = List.copyOf(recentAnomalies);
    }

    /**
     * @return {@code true} when the animal wears an active collar
     */
    public boolean hasActiveDevice() {
        return device != null && device.isActive();
    }
}
