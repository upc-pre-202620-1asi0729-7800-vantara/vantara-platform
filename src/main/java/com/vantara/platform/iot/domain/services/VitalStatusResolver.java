package com.vantara.platform.iot.domain.services;

import com.vantara.platform.iot.domain.model.aggregates.IotDevice;
import com.vantara.platform.iot.domain.model.valueobjects.DeviceStatus;
import com.vantara.platform.iot.domain.model.valueobjects.VitalReading;
import com.vantara.platform.iot.domain.model.valueobjects.VitalStatus;
import com.vantara.platform.iot.domain.model.valueobjects.VitalThresholds;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Resolves the health state of an animal (US030 E02, US044 E02):
 * no active collar is {@code NO_DEVICE}; an offline collar, a missing reading or a reading older than the stale
 * window is {@code NO_SIGNAL}; otherwise the latest reading is evaluated against the thresholds.
 */
public class VitalStatusResolver {

    private final VitalSignsEvaluator evaluator;
    private final Duration staleAfter;

    /**
     * @param evaluator  reading evaluator
     * @param staleAfter age after which the latest reading no longer counts (2 minutes in the contract)
     */
    public VitalStatusResolver(VitalSignsEvaluator evaluator, Duration staleAfter) {
        this.evaluator = Objects.requireNonNull(evaluator, "Evaluator cannot be null");
        this.staleAfter = Objects.requireNonNull(staleAfter, "Stale window cannot be null");
    }

    /**
     * @param device          collar of the animal, or {@code null}
     * @param liveStatus      live connection status of the collar, or {@code null} to use the stored one
     * @param latest          latest live reading, or {@code null}
     * @param thresholds      thresholds of the animal
     * @param now             reference instant
     */
    public VitalStatus resolve(IotDevice device, DeviceStatus liveStatus, VitalReading latest,
                               VitalThresholds thresholds, Instant now) {
        if (device == null || !device.isActive()) {
            return VitalStatus.NO_DEVICE;
        }
        var status = liveStatus != null ? liveStatus : device.getStatus();
        if (status == DeviceStatus.OFFLINE || latest == null) {
            return VitalStatus.NO_SIGNAL;
        }
        if (Duration.between(latest.recordedAt(), now).compareTo(staleAfter) > 0) {
            return VitalStatus.NO_SIGNAL;
        }
        return evaluator.statusOf(evaluator.deviationsOf(latest, thresholds));
    }
}
