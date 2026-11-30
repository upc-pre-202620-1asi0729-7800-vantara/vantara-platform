package com.vantara.platform.iot.infrastructure.simulation;

import com.vantara.platform.iot.application.internal.ingestionservices.VitalsIngestionService;
import com.vantara.platform.iot.application.internal.outboundservices.acl.ExternalLivestockService;
import com.vantara.platform.iot.application.internal.outboundservices.simulation.ScenarioRegistry;
import com.vantara.platform.iot.domain.model.valueobjects.AgeGroup;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.MonitoredAnimal;
import com.vantara.platform.iot.domain.repositories.IotDeviceRepository;
import com.vantara.platform.iot.domain.services.SimulatedVitalsProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * Simulated collars: every {@code iot.simulation.tick-seconds} it generates one reading per active collar and hands
 * it to the ingestion. It only exists with {@code iot.simulation.enabled=true} (off by default; on in one instance).
 *
 * <p>Birth dates are cached per animal so a tick does not query livestock for every collar.</p>
 */
@Component
@ConditionalOnProperty(prefix = "iot.simulation", name = "enabled", havingValue = "true")
public class VitalsSimulationScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(VitalsSimulationScheduler.class);

    private final IotDeviceRepository deviceRepository;
    private final ExternalLivestockService livestock;
    private final ScenarioRegistry scenarios;
    private final VitalsIngestionService ingestion;
    private final Clock clock;
    private final SimulatedVitalsProfile profile = new SimulatedVitalsProfile();
    private final Map<AnimalId, Optional<LocalDate>> birthDates = new ConcurrentHashMap<>();

    public VitalsSimulationScheduler(
            IotDeviceRepository deviceRepository,
            ExternalLivestockService livestock,
            ScenarioRegistry scenarios,
            VitalsIngestionService ingestion,
            Clock clock) {
        this.deviceRepository = deviceRepository;
        this.livestock = livestock;
        this.scenarios = scenarios;
        this.ingestion = ingestion;
        this.clock = clock;
        LOGGER.info("IoT collar simulation enabled");
    }

    @Scheduled(fixedDelayString = "${iot.simulation.tick-seconds:5}", initialDelayString = "${iot.simulation.tick-seconds:5}",
            timeUnit = TimeUnit.SECONDS)
    public void tick() {
        var now = clock.instant();
        var today = LocalDate.ofInstant(now, ZoneOffset.UTC);
        var random = ThreadLocalRandom.current();
        var active = new HashSet<AnimalId>();

        for (var device : deviceRepository.findAllActive()) {
            var animalId = device.getAnimalId();
            active.add(animalId);
            try {
                var birthDate = birthDates.computeIfAbsent(animalId,
                        id -> livestock.findAnimal(id).map(MonitoredAnimal::birthDate));
                var ageGroup = AgeGroup.of(birthDate.orElse(null), today);
                var scenario = scenarios.consume(animalId).orElse(null);
                var reading = profile.sample(animalId, ageGroup, now, scenario, random).orElse(null);
                var telemetry = profile.telemetry(device.getActivatedAt(), now, scenario, random);
                ingestion.ingest(device, ageGroup, telemetry, reading);
            } catch (RuntimeException exception) {
                LOGGER.warn("IoT simulation failed for animal {}: {}", animalId.animalId(), exception.getMessage());
            }
        }
        birthDates.keySet().retainAll(active);
    }
}
