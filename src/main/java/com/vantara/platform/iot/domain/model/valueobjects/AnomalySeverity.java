package com.vantara.platform.iot.domain.model.valueobjects;

/**
 * Severity of an out-of-range vital sign: outside the normal range (warning) or beyond the critical limit.
 */
public enum AnomalySeverity {
    WARNING,
    CRITICAL;

    public boolean isMoreSevereThan(AnomalySeverity other) {
        return other == null || compareTo(other) > 0;
    }
}
