package com.vantara.platform.iot.domain.model.valueobjects;

import java.time.Instant;
import java.util.Objects;

/**
 * Live connection data of a collar: status, battery, signal and last contact.
 *
 * @param status     online or offline
 * @param battery    battery level, 0-100
 * @param signal     signal strength, 0-100
 * @param lastSeenAt last instant the collar transmitted, or {@code null} when it never did
 */
public record DeviceTelemetry(DeviceStatus status, int battery, int signal, Instant lastSeenAt) {
    public DeviceTelemetry {
        Objects.requireNonNull(status, "Device status cannot be null");
        if (battery < 0 || battery > 100) {
            throw new IllegalArgumentException("Battery must be between 0 and 100");
        }
        if (signal < 0 || signal > 100) {
            throw new IllegalArgumentException("Signal must be between 0 and 100");
        }
    }

    public DeviceTelemetry withLastSeenAt(Instant instant) {
        return new DeviceTelemetry(status, battery, signal, instant);
    }
}
