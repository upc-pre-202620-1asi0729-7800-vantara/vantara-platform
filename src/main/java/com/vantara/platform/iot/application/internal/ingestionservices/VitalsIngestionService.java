package com.vantara.platform.iot.application.internal.ingestionservices;

import com.vantara.platform.iot.application.internal.configuration.IotProperties;
import com.vantara.platform.iot.application.internal.outboundservices.live.LiveVitalsStore;
import com.vantara.platform.iot.domain.model.aggregates.IotAnomaly;
import com.vantara.platform.iot.domain.model.aggregates.IotDevice;
import com.vantara.platform.iot.domain.model.aggregates.TelemetrySummary;
import com.vantara.platform.iot.domain.model.valueobjects.AgeGroup;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.AnomalySeverity;
import com.vantara.platform.iot.domain.model.valueobjects.Deviation;
import com.vantara.platform.iot.domain.model.valueobjects.DeviceTelemetry;
import com.vantara.platform.iot.domain.model.valueobjects.EpisodeTransition;
import com.vantara.platform.iot.domain.model.valueobjects.VitalReading;
import com.vantara.platform.iot.domain.model.valueobjects.VitalSign;
import com.vantara.platform.iot.domain.model.valueobjects.VitalThresholds;
import com.vantara.platform.iot.domain.repositories.IotAnomalyRepository;
import com.vantara.platform.iot.domain.repositories.IotDeviceRepository;
import com.vantara.platform.iot.domain.repositories.TelemetrySummaryRepository;
import com.vantara.platform.iot.domain.services.AnomalyEpisodeTracker;
import com.vantara.platform.iot.domain.services.VitalSignsEvaluator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/**
 * Processes the live readings of the collars, whatever produces them (today the backend simulator):
 * reading → live buffer → evaluation → anomaly episodes → interval summary.
 *
 * <p>Only interval summaries and anomaly episodes reach the database. Calls are serialized because the episode
 * tracker and the live buffer are shared by the simulation and the collar commands. Logs record transitions only
 * (episode opened, escalated, resolved), never each reading.</p>
 */
@Service
public class VitalsIngestionService {

    private static final Logger LOGGER = LoggerFactory.getLogger(VitalsIngestionService.class);

    private final IotDeviceRepository deviceRepository;
    private final TelemetrySummaryRepository summaryRepository;
    private final IotAnomalyRepository anomalyRepository;
    private final LiveVitalsStore liveVitals;
    private final Clock clock;
    private final IotProperties properties;
    private final VitalSignsEvaluator evaluator = new VitalSignsEvaluator();
    private final AnomalyEpisodeTracker tracker;
    private final Set<AnimalId> restoreAfterRollback = ConcurrentHashMap.newKeySet();

    public VitalsIngestionService(
            IotDeviceRepository deviceRepository,
            TelemetrySummaryRepository summaryRepository,
            IotAnomalyRepository anomalyRepository,
            LiveVitalsStore liveVitals,
            Clock clock,
            IotProperties properties) {
        this.deviceRepository = deviceRepository;
        this.summaryRepository = summaryRepository;
        this.anomalyRepository = anomalyRepository;
        this.liveVitals = liveVitals;
        this.clock = clock;
        this.properties = properties;
        this.tracker = new AnomalyEpisodeTracker(
                properties.anomaly().confirmReadings(), properties.anomaly().clearReadings());
    }

    /**
     * Restores the episodes still open in storage so they can be resolved after a restart.
     */
    @EventListener(ApplicationReadyEvent.class)
    public synchronized void restoreOpenEpisodes() {
        var open = anomalyRepository.findAllOpen();
        open.forEach(anomaly -> tracker.restoreOpen(
                anomaly.getAnimalId(),
                new Deviation(anomaly.getType(), anomaly.getSeverity(), anomaly.getPeakValue())));
        if (!open.isEmpty()) {
            LOGGER.info("Restored {} open IoT anomaly episodes", open.size());
        }
    }

    /**
     * Ingests one tick of a collar.
     *
     * @param device    active collar
     * @param ageGroup  age group of the animal (selects the thresholds)
     * @param telemetry live connection data; a {@code null} {@code lastSeenAt} keeps the previous one
     * @param reading   the reading, or {@code null} when the collar did not transmit
     */
    @Transactional
    public synchronized void ingest(IotDevice device, AgeGroup ageGroup, DeviceTelemetry telemetry, VitalReading reading) {
        var animalId = device.getAnimalId();
        deviceRepository.lockByAnimalId(animalId)
                .orElseThrow(() -> new IllegalStateException("IoT device no longer exists"));
        if (restoreAfterRollback.remove(animalId)) {
            tracker.forget(animalId);
            anomalyRepository.findAllOpenByAnimalId(animalId).forEach(anomaly -> tracker.restoreOpen(
                    animalId, new Deviation(anomaly.getType(), anomaly.getSeverity(), anomaly.getPeakValue())));
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) restoreAfterRollback.add(animalId);
            }
        });
        var lastSeenAt = reading != null
                ? reading.recordedAt()
                : liveVitals.telemetry(animalId).map(DeviceTelemetry::lastSeenAt).orElse(device.getLastSeenAt());
        liveVitals.updateTelemetry(animalId, telemetry.withLastSeenAt(lastSeenAt));
        if (reading == null) {
            return;
        }

        liveVitals.append(reading).ifPresent(summaryRepository::upsert);

        var deviations = evaluator.deviationsOf(reading, VitalThresholds.forAgeGroup(ageGroup));
        boolean critical = false;
        for (var transition : tracker.track(animalId, deviations)) {
            critical |= apply(device, transition, reading.recordedAt());
        }
        if (critical) {
            // A confirmed critical anomaly flushes the open interval right away
            liveVitals.closeOpenInterval(animalId).ifPresent(summaryRepository::upsert);
        }
    }

    /**
     * Persists the intervals that already ended and the connection data of their collars.
     */
    @Transactional
    public synchronized void flushEndedIntervals() {
        var closed = liveVitals.closeEndedBy(clock.instant());
        persist(closed);
    }

    /**
     * Persists every open interval (shutdown).
     */
    @Transactional
    public synchronized void flushAll() {
        var closed = liveVitals.closeAll();
        persist(closed);
        if (!closed.isEmpty()) {
            LOGGER.info("Flushed {} open IoT summary intervals", closed.size());
        }
    }

    /**
     * Stops monitoring an animal whose collar was removed: flushes its open interval, resolves its open episodes and
     * forgets its live state.
     */
    @Transactional
    public synchronized void detach(AnimalId animalId) {
        var now = clock.instant();
        liveVitals.closeOpenInterval(animalId).ifPresent(summaryRepository::upsert);
        for (var anomaly : anomalyRepository.findAllOpenByAnimalId(animalId)) {
            anomaly.resolve(null, now);
            anomalyRepository.save(anomaly);
        }
        tracker.forget(animalId);
        liveVitals.clear(animalId);
    }

    /**
     * Retention: deletes the summaries older than {@code iot.retention-days}.
     *
     * @return how many summaries were deleted
     */
    @Transactional
    public long purgeExpiredSummaries() {
        var cutoff = clock.instant().minus(Duration.ofDays(properties.retentionDays()));
        long deleted = summaryRepository.deleteAllStartedBefore(cutoff);
        if (deleted > 0) {
            LOGGER.info("Deleted {} IoT summaries older than {} days", deleted, properties.retentionDays());
        }
        return deleted;
    }

    /**
     * @return {@code true} when the transition leaves a critical episode
     */
    private boolean apply(IotDevice device, EpisodeTransition transition, Instant at) {
        var animalId = device.getAnimalId();
        switch (transition.kind()) {
            case OPENED -> {
                // Another process may have opened the same vital-sign episode while this tracker was counting.
                var existing = findOpen(animalId, transition.vitalSign());
                if (existing.isPresent()) {
                    var anomaly = existing.get();
                    boolean escalated = anomaly.escalate(transition.deviation(), at);
                    anomalyRepository.save(anomaly);
                    return escalated;
                }
                var anomaly = anomalyRepository.save(
                        IotAnomaly.open(animalId, device.getRancherId(), transition.deviation(), at));
                LOGGER.info("IoT anomaly {} opened: animal {}, {} {}", anomaly.getId(), animalId.animalId(),
                        anomaly.getType(), anomaly.getSeverity());
                return anomaly.getSeverity() == AnomalySeverity.CRITICAL;
            }
            case ESCALATED -> {
                var open = findOpen(animalId, transition.vitalSign());
                if (open.isEmpty()) {
                    return false;
                }
                var anomaly = open.get();
                boolean escalated = anomaly.escalate(transition.deviation(), at);
                anomalyRepository.save(anomaly);
                if (escalated) {
                    LOGGER.info("IoT anomaly {} escalated to CRITICAL: animal {}", anomaly.getId(), animalId.animalId());
                }
                return escalated;
            }
            case CLOSED -> {
                findOpen(animalId, transition.vitalSign()).ifPresent(anomaly -> {
                    anomaly.resolve(transition.deviation().value(), at);
                    anomalyRepository.save(anomaly);
                    LOGGER.info("IoT anomaly {} resolved: animal {}", anomaly.getId(), animalId.animalId());
                });
                return false;
            }
        }
        return false;
    }

    private Optional<IotAnomaly> findOpen(AnimalId animalId, VitalSign vitalSign) {
        return anomalyRepository.findAllOpenByAnimalId(animalId).stream()
                .filter(anomaly -> anomaly.vitalSign() == vitalSign)
                .findFirst();
    }

    private void persist(List<TelemetrySummary> closed) {
        if (closed.isEmpty()) {
            return;
        }
        closed.forEach(summaryRepository::upsert);
        var animalIds = new HashSet<AnimalId>();
        closed.forEach(summary -> animalIds.add(summary.getAnimalId()));
        for (var device : deviceRepository.findAllByAnimalIds(animalIds)) {
            if (device.isActive()) {
                liveVitals.telemetry(device.getAnimalId()).ifPresent(device::refreshStatus);
                deviceRepository.save(device);
            }
        }
    }
}
