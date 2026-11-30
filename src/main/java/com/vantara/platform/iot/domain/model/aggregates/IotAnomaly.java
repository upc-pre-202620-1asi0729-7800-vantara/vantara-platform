package com.vantara.platform.iot.domain.model.aggregates;

import com.vantara.platform.iot.domain.model.events.AnomalyDetectedEvent;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.AnomalySeverity;
import com.vantara.platform.iot.domain.model.valueobjects.AnomalyType;
import com.vantara.platform.iot.domain.model.valueobjects.Deviation;
import com.vantara.platform.iot.domain.model.valueobjects.RancherId;
import com.vantara.platform.iot.domain.model.valueobjects.VitalSign;
import com.vantara.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;

import java.time.Instant;
import java.util.Objects;

/**
 * Anomaly episode of one vital sign of one animal: it opens after several consecutive out-of-range readings and is
 * resolved after several consecutive in-range readings. One episode is stored per anomaly, never one per reading.
 *
 * <p>Lifecycle: {@code open [WARNING -> CRITICAL] -> resolved}. The severity only escalates; the peak keeps the most
 * extreme value seen.</p>
 */
public class IotAnomaly extends AbstractDomainAggregateRoot<IotAnomaly> {

    private Long id;
    private AnimalId animalId;
    private RancherId rancherId;
    private AnomalyType type;
    private AnomalySeverity severity;
    private double peakValue;
    private Instant detectedAt;
    private Instant resolvedAt;

    private IotAnomaly() {
    }

    /**
     * Opens a confirmed episode.
     *
     * <p>The "anomaly detected" event is recorded by {@link #onOpened(Instant)} once the identifier exists.</p>
     *
     * @param animalId   affected animal
     * @param rancherId  owner of the animal
     * @param deviation  worst deviation seen while confirming the episode
     * @param detectedAt confirmation instant
     */
    public static IotAnomaly open(AnimalId animalId, RancherId rancherId, Deviation deviation, Instant detectedAt) {
        Objects.requireNonNull(deviation, "Deviation cannot be null");
        var anomaly = new IotAnomaly();
        anomaly.animalId = Objects.requireNonNull(animalId, "Animal id cannot be null");
        anomaly.rancherId = Objects.requireNonNull(rancherId, "Rancher id cannot be null");
        anomaly.detectedAt = Objects.requireNonNull(detectedAt, "Detection instant cannot be null");
        anomaly.type = deviation.type();
        anomaly.severity = deviation.severity();
        anomaly.peakValue = deviation.value();
        return anomaly;
    }

    /**
     * Rebuilds an episode from its persisted state. It does not record any domain event.
     */
    public static IotAnomaly reconstitute(
            Long id,
            AnimalId animalId,
            RancherId rancherId,
            AnomalyType type,
            AnomalySeverity severity,
            double peakValue,
            Instant detectedAt,
            Instant resolvedAt
    ) {
        if (id == null || id <= 0L) {
            throw new IllegalArgumentException("Invalid anomaly id");
        }
        var anomaly = open(animalId, rancherId, new Deviation(type, severity, peakValue), detectedAt);
        anomaly.id = id;
        anomaly.resolvedAt = resolvedAt;
        return anomaly;
    }

    /**
     * Records the "anomaly detected" event once the episode has its persistent identifier.
     *
     * @param now instant of the event
     */
    public void onOpened(Instant now) {
        if (id == null) {
            throw new IllegalStateException("The anomaly must be persisted before announcing it");
        }
        registerDetected(peakValue, now);
    }

    /**
     * Applies a new out-of-range reading to the open episode. The peak keeps the most extreme value; the severity
     * escalates from warning to critical and, when it does, a new "anomaly detected" event is recorded.
     *
     * @param deviation deviation of the same vital sign
     * @param now       instant of the reading
     * @return {@code true} when the episode escalated to critical
     */
    public boolean escalate(Deviation deviation, Instant now) {
        Objects.requireNonNull(deviation, "Deviation cannot be null");
        requireOpen();
        if (deviation.vitalSign() != type.vitalSign()) {
            throw new IllegalArgumentException("The deviation belongs to another vital sign");
        }
        if (deviation.type() == type && deviation.isMoreExtremeThan(new Deviation(type, severity, peakValue))) {
            this.peakValue = deviation.value();
        }
        if (deviation.severity().isMoreSevereThan(severity)) {
            this.severity = deviation.severity();
            if (deviation.type() == type) {
                this.peakValue = deviation.value();
            }
            registerDetected(deviation.value(), now);
            return true;
        }
        return false;
    }

    /**
     * Resolves the episode after the vital sign returned to its normal range.
     *
     * @param peak       most extreme value of the episode as tracked in memory, or {@code null} to keep the current
     * @param resolvedAt resolution instant
     */
    public void resolve(Double peak, Instant resolvedAt) {
        Objects.requireNonNull(resolvedAt, "Resolution instant cannot be null");
        requireOpen();
        if (peak != null && new Deviation(type, severity, peak).isMoreExtremeThan(new Deviation(type, severity, peakValue))) {
            this.peakValue = peak;
        }
        this.resolvedAt = resolvedAt.isBefore(detectedAt) ? detectedAt : resolvedAt;
    }

    public boolean isOpen() {
        return resolvedAt == null;
    }

    public VitalSign vitalSign() {
        return type.vitalSign();
    }

    private void requireOpen() {
        if (!isOpen()) {
            throw new IllegalStateException("The anomaly episode is already resolved");
        }
    }

    private void registerDetected(double value, Instant now) {
        registerDomainEvent(new AnomalyDetectedEvent(
                id, animalId.animalId(), rancherId.rancherId(), type, severity, value, detectedAt, now));
    }

    public Long getId() {
        return id;
    }

    public AnimalId getAnimalId() {
        return animalId;
    }

    public RancherId getRancherId() {
        return rancherId;
    }

    public AnomalyType getType() {
        return type;
    }

    public AnomalySeverity getSeverity() {
        return severity;
    }

    public double getPeakValue() {
        return peakValue;
    }

    public Instant getDetectedAt() {
        return detectedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }
}
