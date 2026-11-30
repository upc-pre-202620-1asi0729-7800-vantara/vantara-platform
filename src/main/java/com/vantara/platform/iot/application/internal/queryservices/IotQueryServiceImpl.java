package com.vantara.platform.iot.application.internal.queryservices;

import com.vantara.platform.iot.application.access.IotAccessPolicy;
import com.vantara.platform.iot.application.internal.configuration.IotProperties;
import com.vantara.platform.iot.application.internal.outboundservices.acl.ExternalLivestockService;
import com.vantara.platform.iot.application.internal.outboundservices.acl.ExternalVeterinaryService;
import com.vantara.platform.iot.application.internal.outboundservices.live.LiveVitalsStore;
import com.vantara.platform.iot.application.queryservices.IotQueryService;
import com.vantara.platform.iot.domain.model.aggregates.IotAnomaly;
import com.vantara.platform.iot.domain.model.aggregates.IotDevice;
import com.vantara.platform.iot.domain.model.aggregates.TelemetrySummary;
import com.vantara.platform.iot.domain.model.queries.GetAnimalVitalsQuery;
import com.vantara.platform.iot.domain.model.queries.GetAnomaliesQuery;
import com.vantara.platform.iot.domain.model.queries.GetDevicesQuery;
import com.vantara.platform.iot.domain.model.queries.GetIotReportQuery;
import com.vantara.platform.iot.domain.model.queries.GetMonitoringSnapshotQuery;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalVitals;
import com.vantara.platform.iot.domain.model.valueobjects.IotReport;
import com.vantara.platform.iot.domain.model.valueobjects.IotViewer;
import com.vantara.platform.iot.domain.model.valueobjects.MonitoredAnimal;
import com.vantara.platform.iot.domain.model.valueobjects.MonitoringSnapshot;
import com.vantara.platform.iot.domain.model.valueobjects.MonitoringSummary;
import com.vantara.platform.iot.domain.model.valueobjects.RancherId;
import com.vantara.platform.iot.domain.model.valueobjects.VitalReading;
import com.vantara.platform.iot.domain.model.valueobjects.VitalThresholds;
import com.vantara.platform.iot.domain.repositories.IotAnomalyRepository;
import com.vantara.platform.iot.domain.repositories.IotDeviceRepository;
import com.vantara.platform.iot.domain.repositories.TelemetrySummaryRepository;
import com.vantara.platform.iot.domain.services.IotReportCalculator;
import com.vantara.platform.iot.domain.services.VitalSignsEvaluator;
import com.vantara.platform.iot.domain.services.VitalStatusResolver;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Implementation of {@link IotQueryService}. Live data comes from the in-memory buffer; history (summaries and
 * anomaly episodes) from the database.
 */
@Service
public class IotQueryServiceImpl implements IotQueryService {

    private static final Duration RECENT_ANOMALIES_WINDOW = Duration.ofHours(24);
    private static final int RECENT_ANOMALIES_LIMIT = 20;

    private final IotDeviceRepository deviceRepository;
    private final TelemetrySummaryRepository summaryRepository;
    private final IotAnomalyRepository anomalyRepository;
    private final LiveVitalsStore liveVitals;
    private final ExternalLivestockService livestock;
    private final ExternalVeterinaryService veterinary;
    private final IotAccessPolicy accessPolicy;
    private final Clock clock;
    private final VitalStatusResolver statusResolver;
    private final IotReportCalculator reportCalculator = new IotReportCalculator();

    public IotQueryServiceImpl(
            IotDeviceRepository deviceRepository,
            TelemetrySummaryRepository summaryRepository,
            IotAnomalyRepository anomalyRepository,
            LiveVitalsStore liveVitals,
            ExternalLivestockService livestock,
            ExternalVeterinaryService veterinary,
            IotAccessPolicy accessPolicy,
            IotProperties properties,
            Clock clock) {
        this.deviceRepository = deviceRepository;
        this.summaryRepository = summaryRepository;
        this.anomalyRepository = anomalyRepository;
        this.liveVitals = liveVitals;
        this.livestock = livestock;
        this.veterinary = veterinary;
        this.accessPolicy = accessPolicy;
        this.clock = clock;
        this.statusResolver = new VitalStatusResolver(new VitalSignsEvaluator(), properties.status().staleAfter());
    }

    @Override
    public MonitoringSnapshot handle(GetMonitoringSnapshotQuery query) {
        var now = clock.instant();
        var animals = visibleAnimals(query.viewer());
        var devices = devicesByAnimal(animals);
        var vitals = animals.stream()
                .map(animal -> vitalsOf(animal, devices.get(animal.animalId()), now, List.of()))
                .toList();
        var summary = MonitoringSummary.of(vitals.stream().map(AnimalVitals::status).toList());
        return new MonitoringSnapshot(summary, vitals, now);
    }

    @Override
    public Optional<AnimalVitals> handle(GetAnimalVitalsQuery query) {
        var now = clock.instant();
        return visibleAnimal(query.viewer(), query.animalId()).map(animal -> {
            var device = deviceRepository.findByAnimalId(animal.animalId()).orElse(null);
            var recent = anomalyRepository.search(
                            List.of(animal.animalId()), now.minus(RECENT_ANOMALIES_WINDOW), now, null).stream()
                    .limit(RECENT_ANOMALIES_LIMIT)
                    .toList();
            return vitalsOf(animal, device, now, recent);
        });
    }

    @Override
    public List<IotAnomaly> handle(GetAnomaliesQuery query) {
        List<AnimalId> animalIds;
        if (query.animalId() != null) {
            if (visibleAnimal(query.viewer(), query.animalId()).isEmpty()) {
                return List.of();
            }
            animalIds = List.of(query.animalId());
        } else {
            animalIds = visibleAnimals(query.viewer()).stream().map(MonitoredAnimal::animalId).toList();
        }
        return anomalyRepository.search(animalIds, query.from(), query.to(), query.severity());
    }

    @Override
    public IotReport handle(GetIotReportQuery query) {
        var to = clock.instant();
        var from = to.minus(query.period().duration());
        var visible = visibleAnimals(query.viewer());
        var devices = devicesByAnimal(visible);
        // Animals that ever had a collar: a removed collar keeps its history until retention deletes it
        var animals = visible.stream()
                .filter(animal -> devices.containsKey(animal.animalId()))
                .toList();
        var animalIds = animals.stream().map(MonitoredAnimal::animalId).toList();

        var summaries = new ArrayList<>(summaryRepository.findAllByAnimalIdsAndIntervalStartBetween(animalIds, from, to));
        animalIds.forEach(id -> liveVitals.openSummary(id)
                .filter(open -> !open.getIntervalStart().isBefore(from))
                .ifPresent(summaries::add));
        var summariesByAnimal = summaries.stream().collect(Collectors.groupingBy(TelemetrySummary::getAnimalId));
        var anomaliesByAnimal = anomalyRepository.search(animalIds, from, to, null).stream()
                .collect(Collectors.groupingBy(IotAnomaly::getAnimalId, Collectors.counting()));

        var rows = animals.stream()
                .map(animal -> reportCalculator.rowFor(
                        animal,
                        summariesByAnimal.getOrDefault(animal.animalId(), List.of()),
                        anomaliesByAnimal.getOrDefault(animal.animalId(), 0L)))
                .toList();
        return new IotReport(query.period(), from, to, rows);
    }

    @Override
    public List<IotDevice> handle(GetDevicesQuery query) {
        var devices = deviceRepository.findAllByRancherId(query.rancherId());
        // Live connection data is shown but not stored here (devices are refreshed on each interval flush)
        devices.stream()
                .filter(IotDevice::isActive)
                .forEach(device -> liveVitals.telemetry(device.getAnimalId()).ifPresent(device::refreshStatus));
        return devices;
    }

    private AnimalVitals vitalsOf(MonitoredAnimal animal, IotDevice device, Instant now, List<IotAnomaly> recent) {
        var ageGroup = animal.ageGroupOn(today(now));
        var thresholds = VitalThresholds.forAgeGroup(ageGroup);
        boolean active = device != null && device.isActive();
        var telemetry = active ? liveVitals.telemetry(animal.animalId()).orElse(device.telemetry()) : null;
        var latest = active ? liveVitals.latest(animal.animalId()).orElse(null) : null;
        List<VitalReading> series = active ? liveVitals.series(animal.animalId()) : List.of();
        var status = statusResolver.resolve(device, telemetry == null ? null : telemetry.status(), latest, thresholds, now);
        return new AnimalVitals(animal, device, telemetry, latest, status, ageGroup, thresholds, series, recent);
    }

    private List<MonitoredAnimal> visibleAnimals(IotViewer viewer) {
        if (!accessPolicy.canUseIot(viewer)) {
            return List.of();
        }
        if (viewer.isRancher()) {
            return livestock.listAnimalsOf(new RancherId(viewer.userId()));
        }
        return livestock.findAnimals(veterinary.animalsAssignedTo(viewer.userId()));
    }

    private Optional<MonitoredAnimal> visibleAnimal(IotViewer viewer, AnimalId animalId) {
        if (!accessPolicy.canUseIot(viewer)) {
            return Optional.empty();
        }
        var animal = livestock.findAnimal(animalId);
        if (viewer.isRancher()) {
            return animal.filter(found -> found.rancherId().rancherId().equals(viewer.userId()));
        }
        return animal.filter(found -> veterinary.animalsAssignedTo(viewer.userId()).contains(animalId));
    }

    private Map<AnimalId, IotDevice> devicesByAnimal(List<MonitoredAnimal> animals) {
        return deviceRepository.findAllByAnimalIds(animals.stream().map(MonitoredAnimal::animalId).toList()).stream()
                .collect(Collectors.toMap(IotDevice::getAnimalId, Function.identity()));
    }

    private static LocalDate today(Instant now) {
        return LocalDate.ofInstant(now, ZoneOffset.UTC);
    }
}
