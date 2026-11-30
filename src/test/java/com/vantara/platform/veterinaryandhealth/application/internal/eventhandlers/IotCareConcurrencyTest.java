package com.vantara.platform.veterinaryandhealth.application.internal.eventhandlers;

import com.vantara.platform.iot.domain.model.valueobjects.*;
import com.vantara.platform.iot.infrastructure.persistence.jpa.entities.IotAnomalyPersistenceEntity;
import com.vantara.platform.iot.infrastructure.persistence.jpa.repositories.IotAnomalyPersistenceRepository;
import com.vantara.platform.iot.interfaces.events.AnomalyDetectedIntegrationEvent;
import com.vantara.platform.livestockmanagement.interfaces.acl.*;
import com.vantara.platform.notifications.application.commandservices.NotificationCommandService;
import com.vantara.platform.veterinaryandhealth.application.queryservices.VeterinarianQueryService;
import com.vantara.platform.veterinaryandhealth.domain.repositories.*;
import com.vantara.platform.veterinaryandhealth.infrastructure.persistence.jpa.repositories.IotCarePersistenceRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
class IotCareConcurrencyTest {
    @Autowired IotAnomalyPersistenceRepository anomalies;
    @Autowired IotCarePersistenceRepository care;
    @Autowired TransactionTemplate transactions;

    @Test void concurrentDeliveryCreatesOnePersistedDecisionAndOneNotification() throws Exception {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        var anomaly = new IotAnomalyPersistenceEntity();
        anomaly.setAnimalId("concurrent-animal"); anomaly.setRancherId("1");
        anomaly.setType(AnomalyType.TEMPERATURE_HIGH); anomaly.setSeverity(AnomalySeverity.CRITICAL);
        anomaly.setPeakValue(41.2); anomaly.setDetectedAt(now);
        Long id = transactions.execute(status -> anomalies.saveAndFlush(anomaly).getId());
        var livestock = mock(LivestockContextFacade.class);
        when(livestock.findAnimalById("concurrent-animal")).thenReturn(Optional.of(new AnimalRecord(
                "concurrent-animal", "1", "lot", "A1", "Deivi", "bovine", "breed", "male",
                LocalDate.of(2020,1,1), null, null, "active", null, LocalDate.of(2020,1,1), null, null)));
        var notifications = mock(NotificationCommandService.class);
        var handler = new IotCareHandler(anomalies, care, mock(AppointmentRepository.class),
                mock(AppointmentAnimalRepository.class), mock(VeterinarianQueryService.class), livestock,
                notifications, Clock.fixed(now, ZoneOffset.UTC));
        var event = new AnomalyDetectedIntegrationEvent(id, "concurrent-animal", "1", "TEMPERATURE_HIGH", "CRITICAL", 41.2, now, now);
        var gate = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            Callable<Void> work = () -> { gate.await(); transactions.executeWithoutResult(status -> handler.on(event)); return null; };
            var first = pool.submit(work); var second = pool.submit(work); gate.countDown();
            first.get(20, TimeUnit.SECONDS); second.get(20, TimeUnit.SECONDS);
        }
        assertEquals("PENDING_ASSIGNMENT", care.findById(id).orElseThrow().getStatus());
        verify(notifications, times(1)).handle(any(com.vantara.platform.notifications.application.commands.CreateNotificationCommand.class));
    }
}
