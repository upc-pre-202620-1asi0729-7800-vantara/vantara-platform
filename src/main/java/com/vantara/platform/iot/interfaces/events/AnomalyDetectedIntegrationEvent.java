package com.vantara.platform.iot.interfaces.events;

import java.time.Instant;

/**
 * Integration event published when an IoT anomaly episode is confirmed or escalates to critical.
 *
 * <p>Published language of the IoT context (JDK types only). Consumers that must only react to committed data listen
 * with {@code @TransactionalEventListener(phase = AFTER_COMMIT)}. It is the hook for the rancher health alert and the
 * automatic appointment, which are built in later phases.</p>
 *
 * @param anomalyId  identifier of the episode
 * @param animalId   affected animal
 * @param rancherId  owner of the animal
 * @param type       {@code HEART_RATE_HIGH}, {@code HEART_RATE_LOW}, {@code TEMPERATURE_HIGH} or {@code TEMPERATURE_LOW}
 * @param severity   {@code WARNING} or {@code CRITICAL}
 * @param value      value that triggered the event (bpm or degrees Celsius)
 * @param detectedAt instant the episode was confirmed
 * @param occurredAt instant the event was raised
 */
public record AnomalyDetectedIntegrationEvent(
        Long anomalyId,
        String animalId,
        String rancherId,
        String type,
        String severity,
        double value,
        Instant detectedAt,
        Instant occurredAt
) {

    public boolean isCritical() {
        return "CRITICAL".equals(severity);
    }
}
