package com.vantara.platform.veterinaryandhealth.application.internal.eventhandlers;

import com.vantara.platform.iot.interfaces.events.AnomalyDetectedIntegrationEvent;
import com.vantara.platform.iot.infrastructure.persistence.jpa.repositories.IotAnomalyPersistenceRepository;
import com.vantara.platform.livestockmanagement.interfaces.acl.LivestockContextFacade;
import com.vantara.platform.notifications.application.commands.CreateNotificationCommand;
import com.vantara.platform.notifications.application.commandservices.NotificationCommandService;
import com.vantara.platform.notifications.domain.model.valueobjects.*;
import com.vantara.platform.veterinaryandhealth.application.queryservices.VeterinarianQueryService;
import com.vantara.platform.veterinaryandhealth.domain.model.aggregates.Appointment;
import com.vantara.platform.veterinaryandhealth.domain.model.aggregates.AppointmentAnimal;
import com.vantara.platform.veterinaryandhealth.domain.model.valueobjects.*;
import com.vantara.platform.veterinaryandhealth.domain.repositories.AppointmentAnimalRepository;
import com.vantara.platform.veterinaryandhealth.domain.repositories.AppointmentRepository;
import com.vantara.platform.veterinaryandhealth.infrastructure.persistence.jpa.entities.IotCarePersistenceEntity;
import com.vantara.platform.veterinaryandhealth.infrastructure.persistence.jpa.repositories.IotCarePersistenceRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Creates the care decision synchronously in the anomaly transaction. */
@Service
public class IotCareHandler {
    private final IotAnomalyPersistenceRepository anomalies;
    private final IotCarePersistenceRepository care;
    private final AppointmentRepository appointments;
    private final AppointmentAnimalRepository links;
    private final VeterinarianQueryService veterinarians;
    private final LivestockContextFacade livestock;
    private final NotificationCommandService notifications;
    private final Clock clock;

    public IotCareHandler(IotAnomalyPersistenceRepository anomalies, IotCarePersistenceRepository care,
                          AppointmentRepository appointments, AppointmentAnimalRepository links,
                          VeterinarianQueryService veterinarians, LivestockContextFacade livestock,
                          NotificationCommandService notifications, Clock clock) {
        this.anomalies = anomalies; this.care = care; this.appointments = appointments; this.links = links;
        this.veterinarians = veterinarians; this.livestock = livestock; this.notifications = notifications; this.clock = clock;
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(AnomalyDetectedIntegrationEvent event) {
        if (!event.isCritical()) return;
        anomalies.lockById(event.anomalyId()).orElseThrow(() -> new IllegalStateException("Anomaly not found"));
        if (care.existsById(event.anomalyId())) return;
        var animal = livestock.findAnimalById(event.animalId())
                .filter(a -> a.rancherId().equals(event.rancherId()))
                .orElseThrow(() -> new IllegalStateException("Animal or owner unavailable for IoT care"));
        long rancherId = Long.parseLong(event.rancherId());
        Set<Long> eligible = veterinarians.getAllVeterinarians().stream().map(v -> v.id()).collect(Collectors.toSet());
        var veterinarian = links.findAllByAnimalId(new AnimalId(event.animalId())).stream()
                .map(link -> appointments.findById(link.getAppointmentId()).orElse(null))
                .filter(a -> a != null && a.getRancherId().value().equals(rancherId))
                .filter(a -> eligible.contains(a.getVeterinarianId().value()))
                .max(Comparator.comparing(Appointment::getScheduledAt).thenComparing(Appointment::getId));
        var decision = new IotCarePersistenceEntity();
        decision.setAnomalyId(event.anomalyId()); decision.setAnimalId(event.animalId());
        decision.setRancherId(rancherId); decision.setDetectedAt(event.detectedAt());
        String animalLabel = animal.name() + " (arete " + animal.earTag() + ", ID " + animal.id() + ")";
        String unit = event.type().startsWith("TEMPERATURE") ? "°C" : "lpm";
        String detail = "%s: %s, valor %s %s, gravedad %s, detectada %s".formatted(
                animalLabel, event.type(), event.value(), unit, event.severity(), event.detectedAt());
        if (veterinarian.isEmpty()) {
            decision.setStatus("PENDING_ASSIGNMENT");
            care.save(decision);
            notifications.handle(new CreateNotificationCommand(new RecipientId(rancherId), NotificationType.HEALTH_ALERT,
                    new NotificationContent("Atención veterinaria pendiente de asignación",
                            detail + ". No hay veterinario previamente relacionado y elegible; requiere asignación manual."),
                    new RelatedEntity("Animal", event.animalId())));
            return;
        }
        var appointmentId = UUID.randomUUID().toString();
        var reason = "IoT: " + event.type() + " valor " + event.value() + " " + unit + " (CRITICAL)";
        var appointment = Appointment.schedule(appointmentId, new UserId(rancherId),
                veterinarian.get().getVeterinarianId(), new UserId(rancherId), AppointmentOrigin.IOT,
                LocalDateTime.ofInstant(event.detectedAt(), ZoneOffset.UTC), reason, clock.instant());
        appointments.save(appointment);
        links.save(AppointmentAnimal.link(UUID.randomUUID().toString(), appointmentId, new AnimalId(event.animalId())));
        decision.setStatus("SCHEDULED"); decision.setAppointmentId(appointmentId); care.save(decision);
        notifications.handle(new CreateNotificationCommand(new RecipientId(appointment.getVeterinarianId().value()),
                NotificationType.HEALTH_ALERT, new NotificationContent("Cita veterinaria IoT crítica",
                detail + ". Motivo: " + reason + ". Cita " + appointmentId + "; ganadero " + rancherId + "."),
                new RelatedEntity("Appointment", appointmentId)));
    }
}
