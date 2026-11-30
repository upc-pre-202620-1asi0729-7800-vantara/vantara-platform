package com.vantara.platform.iot.domain.model.valueobjects;

import java.util.Objects;

/**
 * Report line of one animal over the selected period (US044).
 *
 * @param animal      the animal
 * @param heartRate   pulse stats, or {@code null} when there were no samples
 * @param temperature temperature stats, or {@code null} when there were no samples
 * @param sampleCount readings summarized in the period
 * @param anomalies   anomaly episodes detected in the period
 */
public record IotReportRow(
        MonitoredAnimal animal,
        MetricStats heartRate,
        MetricStats temperature,
        int sampleCount,
        long anomalies
) {
    public IotReportRow {
        Objects.requireNonNull(animal, "Animal cannot be null");
        if (sampleCount < 0 || anomalies < 0) {
            throw new IllegalArgumentException("Counts cannot be negative");
        }
    }
}
