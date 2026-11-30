package com.vantara.platform.iot.domain.model.valueobjects;

/**
 * Health state of an animal derived from its collar and latest reading.
 */
public enum VitalStatus {
    NORMAL,
    WARNING,
    CRITICAL,
    /** The collar is offline, or there is no reading inside the stale window. */
    NO_SIGNAL,
    /** The animal has no active collar. */
    NO_DEVICE
}
