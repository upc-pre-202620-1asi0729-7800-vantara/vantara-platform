package com.vantara.platform.notifications.application.internal.eventhandlers;

import com.vantara.platform.iot.interfaces.events.AnomalyDetectedIntegrationEvent;
import com.vantara.platform.notifications.application.commands.CreateNotificationCommand;
import com.vantara.platform.notifications.application.commandservices.NotificationCommandService;
import com.vantara.platform.notifications.domain.model.valueobjects.NotificationContent;
import com.vantara.platform.notifications.domain.model.valueobjects.NotificationType;
import com.vantara.platform.notifications.domain.model.valueobjects.RecipientId;
import com.vantara.platform.notifications.domain.model.valueobjects.RelatedEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Locale;

/**
 * Sends a {@link NotificationType#HEALTH_ALERT} to the rancher that owns the animal when IoT confirms an anomaly
 * episode or escalates it to critical. Warnings are notified too, so a rancher gets one alert when an episode is
 * confirmed and another one if it becomes critical.
 *
 * <p>It runs after the IoT transaction commits, in its own transaction: a notification failure never undoes the
 * anomaly, and an anomaly that rolls back never notifies.</p>
 */
@Service
public class IotAnomalyNotificationHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(IotAnomalyNotificationHandler.class);
    private static final String RELATED_ANIMAL = "Animal";

    private final NotificationCommandService commandService;

    public IotAnomalyNotificationHandler(NotificationCommandService commandService) {
        this.commandService = commandService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(AnomalyDetectedIntegrationEvent event) {
        CreateNotificationCommand command;
        try {
            command = new CreateNotificationCommand(
                    new RecipientId(Long.parseLong(event.rancherId())),
                    NotificationType.HEALTH_ALERT,
                    contentOf(event),
                    new RelatedEntity(RELATED_ANIMAL, event.animalId()));
        } catch (IllegalArgumentException exception) {
            // Invalid data (for example a non-numeric rancher id) is skipped, never retried
            LOGGER.warn("IoT anomaly {} not notified: {}", event.anomalyId(), exception.getMessage());
            return;
        }
        commandService.handle(command);
    }

    private static NotificationContent contentOf(AnomalyDetectedIntegrationEvent event) {
        var vital = vitalLabel(event.type());
        var severity = event.isCritical() ? "crítica" : "advertencia";
        var title = (event.isCritical() ? "Alerta crítica de salud: " : "Alerta de salud: ") + vital;
        var description = "El collar IoT detectó %s (%s) con un valor de %s. Revisa al animal en el monitor IoT."
                .formatted(vital, severity, valueWithUnit(event));
        return new NotificationContent(title, description);
    }

    private static String vitalLabel(String type) {
        return switch (type) {
            case "HEART_RATE_HIGH" -> "pulso alto";
            case "HEART_RATE_LOW" -> "pulso bajo";
            case "TEMPERATURE_HIGH" -> "temperatura alta";
            case "TEMPERATURE_LOW" -> "temperatura baja";
            default -> "un signo vital fuera de rango";
        };
    }

    private static String valueWithUnit(AnomalyDetectedIntegrationEvent event) {
        if (event.type() != null && event.type().startsWith("TEMPERATURE")) {
            return String.format(Locale.ROOT, "%.1f °C", event.value());
        }
        return String.format(Locale.ROOT, "%.0f lpm", event.value());
    }
}
