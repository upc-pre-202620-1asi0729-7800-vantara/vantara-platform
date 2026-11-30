package com.vantara.platform.iot.application.internal.eventhandlers;

import com.vantara.platform.iot.domain.model.events.AnomalyDetectedEvent;
import com.vantara.platform.iot.interfaces.events.AnomalyDetectedIntegrationEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * Translates {@link AnomalyDetectedEvent} into {@link AnomalyDetectedIntegrationEvent}, the only form in which an IoT
 * anomaly crosses the boundary of the context.
 */
@Service
public class AnomalyDetectedEventHandler {

    private final ApplicationEventPublisher eventPublisher;

    public AnomalyDetectedEventHandler(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @EventListener
    public void on(AnomalyDetectedEvent event) {
        eventPublisher.publishEvent(new AnomalyDetectedIntegrationEvent(
                event.anomalyId(),
                event.animalId(),
                event.rancherId(),
                event.type().name(),
                event.severity().name(),
                event.value(),
                event.detectedAt(),
                event.occurredAt()));
    }
}
