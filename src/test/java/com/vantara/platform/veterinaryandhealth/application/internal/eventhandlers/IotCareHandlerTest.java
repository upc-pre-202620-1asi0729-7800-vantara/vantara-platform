package com.vantara.platform.veterinaryandhealth.application.internal.eventhandlers;

import com.vantara.platform.iot.interfaces.events.AnomalyDetectedIntegrationEvent;
import com.vantara.platform.iot.infrastructure.persistence.jpa.entities.IotAnomalyPersistenceEntity;
import com.vantara.platform.iot.infrastructure.persistence.jpa.repositories.IotAnomalyPersistenceRepository;
import com.vantara.platform.livestockmanagement.interfaces.acl.*;
import com.vantara.platform.notifications.application.commandservices.NotificationCommandService;
import com.vantara.platform.notifications.application.commands.CreateNotificationCommand;
import com.vantara.platform.veterinaryandhealth.application.queryservices.VeterinarianQueryService;
import com.vantara.platform.veterinaryandhealth.domain.model.aggregates.*;
import com.vantara.platform.veterinaryandhealth.domain.model.valueobjects.*;
import com.vantara.platform.veterinaryandhealth.domain.repositories.*;
import com.vantara.platform.veterinaryandhealth.infrastructure.persistence.jpa.entities.IotCarePersistenceEntity;
import com.vantara.platform.veterinaryandhealth.infrastructure.persistence.jpa.repositories.IotCarePersistenceRepository;
import com.vantara.platform.veterinaryandhealth.interfaces.rest.resources.VeterinarianResource;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class IotCareHandlerTest {
    final IotAnomalyPersistenceRepository anomalies = mock(IotAnomalyPersistenceRepository.class);
    final IotCarePersistenceRepository care = mock(IotCarePersistenceRepository.class);
    final AppointmentRepository appointments = mock(AppointmentRepository.class);
    final AppointmentAnimalRepository links = mock(AppointmentAnimalRepository.class);
    final VeterinarianQueryService veterinarians = mock(VeterinarianQueryService.class);
    final LivestockContextFacade livestock = mock(LivestockContextFacade.class);
    final NotificationCommandService notifications = mock(NotificationCommandService.class);
    final Instant now = Instant.parse("2026-01-01T12:00:00Z");
    final IotCareHandler handler = new IotCareHandler(anomalies, care, appointments, links,
            veterinarians, livestock, notifications, Clock.fixed(now, ZoneOffset.UTC));
    AnomalyDetectedIntegrationEvent event(String severity) {
        return new AnomalyDetectedIntegrationEvent(5L, "animal", "1", "TEMPERATURE_HIGH", severity, 41.2, now, now);
    }
    @BeforeEach void setup() {
        when(anomalies.lockById(5L)).thenReturn(Optional.of(new IotAnomalyPersistenceEntity()));
        when(livestock.findAnimalById("animal")).thenReturn(Optional.of(new AnimalRecord(
                "animal", "1", "lot", "A1", "Deivi", "bovine", "breed", "male",
                LocalDate.of(2020,1,1), null, null, "active", null, LocalDate.of(2020,1,1), null, null)));
    }
    @Test void warningDoesNotCreateCare() {
        handler.on(event("WARNING")); verifyNoInteractions(care, appointments, notifications);
    }
    @Test void missingEligibleVeterinarianPersistsPendingAndNotifiesRancher() {
        handler.on(event("CRITICAL"));
        var saved = ArgumentCaptor.forClass(IotCarePersistenceEntity.class);
        verify(care).save(saved.capture()); assertEquals("PENDING_ASSIGNMENT", saved.getValue().getStatus());
        verify(appointments, never()).save(any());
        var notice = ArgumentCaptor.forClass(CreateNotificationCommand.class);
        verify(notifications).handle(notice.capture()); assertEquals(1L, notice.getValue().recipient().value());
    }
    @Test void eligiblePreviousVeterinarianGetsOneAppointmentAndNotice() {
        var old = Appointment.schedule("old", new UserId(1L), new UserId(2L), new UserId(1L),
                AppointmentOrigin.RANCHER_REQUEST, LocalDateTime.ofInstant(now.minusSeconds(60), ZoneOffset.UTC), "check", now);
        when(links.findAllByAnimalId(any())).thenReturn(List.of(AppointmentAnimal.link("link", "old", new AnimalId("animal"))));
        when(appointments.findById("old")).thenReturn(Optional.of(old));
        when(veterinarians.getAllVeterinarians()).thenReturn(List.of(new VeterinarianResource(2L, "Vet", "vet@example.com")));
        handler.on(event("CRITICAL"));
        var saved = ArgumentCaptor.forClass(Appointment.class); verify(appointments).save(saved.capture());
        assertEquals(AppointmentOrigin.IOT, saved.getValue().getOrigin());
        assertEquals(LocalDateTime.ofInstant(now, ZoneOffset.UTC), saved.getValue().getScheduledAt());
        assertEquals(2L, saved.getValue().getVeterinarianId().value());
        verify(links).save(any());
        var notice = ArgumentCaptor.forClass(CreateNotificationCommand.class);
        verify(notifications).handle(notice.capture()); assertEquals(2L, notice.getValue().recipient().value());
    }
    @Test void existingDecisionStopsRepeatedEvent() {
        when(care.existsById(5L)).thenReturn(true); handler.on(event("CRITICAL"));
        verifyNoInteractions(appointments, links, veterinarians, livestock, notifications);
    }
}
