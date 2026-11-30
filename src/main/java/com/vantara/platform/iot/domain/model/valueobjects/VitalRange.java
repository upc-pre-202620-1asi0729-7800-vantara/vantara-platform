package com.vantara.platform.iot.domain.model.valueobjects;

import java.util.Optional;

/**
 * Normal range of a vital sign with the outer limits that separate a warning from a critical value.
 *
 * @param min         lower bound of the normal range (inclusive)
 * @param max         upper bound of the normal range (inclusive)
 * @param criticalMin below this value the reading is critical
 * @param criticalMax above this value the reading is critical
 */
public record VitalRange(double min, double max, double criticalMin, double criticalMax) {
    public VitalRange {
        if (!(criticalMin <= min && min <= max && max <= criticalMax)) {
            throw new IllegalArgumentException("A vital range requires criticalMin <= min <= max <= criticalMax");
        }
    }

    /**
     * @return empty when the value is inside the normal range; otherwise its severity
     */
    public Optional<AnomalySeverity> severityOf(double value) {
        if (value > max) {
            return Optional.of(value > criticalMax ? AnomalySeverity.CRITICAL : AnomalySeverity.WARNING);
        }
        if (value < min) {
            return Optional.of(value < criticalMin ? AnomalySeverity.CRITICAL : AnomalySeverity.WARNING);
        }
        return Optional.empty();
    }
}
