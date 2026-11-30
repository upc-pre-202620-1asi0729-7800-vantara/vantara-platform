package com.vantara.platform.iot.domain.model.valueobjects;

/**
 * Pulse of an animal in beats per minute.
 *
 * @param beatsPerMinute whole beats per minute, between 0 and 300
 */
public record HeartRate(int beatsPerMinute) {
    public static final int MIN = 0;
    public static final int MAX = 300;

    public HeartRate {
        if (beatsPerMinute < MIN || beatsPerMinute > MAX) {
            throw new IllegalArgumentException("Heart rate must be between %d and %d bpm".formatted(MIN, MAX));
        }
    }
}
