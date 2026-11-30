package com.vantara.platform.iot.domain.model.events;

import com.vantara.platform.iot.domain.model.valueobjects.AnomalySeverity;
import com.vantara.platform.iot.domain.model.valueobjects.AnomalyType;
import com.vantara.platform.shared.domain.model.events.DomainEvent;

import java.time.Instant;

/**
 * An anomaly episode was confirmed, or an open episode escalated to {@link AnomalySeverity#CRITICAL}.
 *
 * @param anomalyId  identifier of the episode
 * @param animalId   affected animal
 * @param rancherId  owner of the animal
 * @param type       vital sign and direction
 * @param severity   severity at the moment of the event
 * @param value      value that triggered the event
 * @param detectedAt instant the episode was confirmed
 * @param occurredAt instant the event was raised
 */
public record AnomalyDetectedEvent(
        Long anomalyId,
        String animalId,
        String rancherId,
        AnomalyType type,
        AnomalySeverity severity,
        double value,
        Instant detectedAt,
        Instant occurredAt
) implements DomainEvent {
}
