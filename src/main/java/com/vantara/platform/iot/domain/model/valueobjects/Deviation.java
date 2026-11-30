package com.vantara.platform.iot.domain.model.valueobjects;

import java.util.Objects;

/**
 * An out-of-range vital sign found in a reading.
 *
 * @param type     vital sign and direction
 * @param severity warning or critical
 * @param value    measured value
 */
public record Deviation(AnomalyType type, AnomalySeverity severity, double value) {
    public Deviation {
        Objects.requireNonNull(type, "Anomaly type cannot be null");
        Objects.requireNonNull(severity, "Anomaly severity cannot be null");
    }

    public VitalSign vitalSign() {
        return type.vitalSign();
    }

    /**
     * @return {@code true} when both deviations have the same type and this value is further from the normal range
     */
    public boolean isMoreExtremeThan(Deviation other) {
        if (other == null) {
            return true;
        }
        if (type != other.type) {
            return false;
        }
        return type.isHigh() ? value > other.value : value < other.value;
    }

    /**
     * @return the more severe deviation; on a tie, the more extreme one
     */
    public static Deviation worst(Deviation current, Deviation candidate) {
        if (current == null) {
            return candidate;
        }
        if (candidate.severity.isMoreSevereThan(current.severity)) {
            return candidate;
        }
        if (candidate.severity == current.severity && candidate.isMoreExtremeThan(current)) {
            return candidate;
        }
        return current;
    }
}
