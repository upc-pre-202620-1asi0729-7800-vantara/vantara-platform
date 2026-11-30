package com.vantara.platform.iot.domain.model.aggregates;

import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.MetricStats;
import com.vantara.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;

import java.time.Instant;
import java.util.Objects;

/**
 * Pulse and temperature summary of one animal over one interval. It is the only telemetry that is persisted:
 * individual readings never are.
 *
 * <p>Invariants: {@code sampleCount > 0}, each {@link MetricStats} keeps {@code min <= avg <= max}, and there is at
 * most one summary per {@code (animalId, intervalStart)}. A second summary for the same interval is folded in with
 * {@link #merge(TelemetrySummary)}.</p>
 */
public class TelemetrySummary extends AbstractDomainAggregateRoot<TelemetrySummary> {

    private Long id;
    private AnimalId animalId;
    private Instant intervalStart;
    private MetricStats heartRate;
    private MetricStats temperature;
    private int sampleCount;

    private TelemetrySummary() {
    }

    /**
     * Creates the summary of an interval.
     *
     * @param animalId      summarized animal
     * @param intervalStart start of the interval (UTC, aligned to the interval length)
     * @param heartRate     pulse stats
     * @param temperature   temperature stats
     * @param sampleCount   readings summarized, greater than zero
     */
    public static TelemetrySummary of(
            AnimalId animalId,
            Instant intervalStart,
            MetricStats heartRate,
            MetricStats temperature,
            int sampleCount
    ) {
        var summary = new TelemetrySummary();
        summary.assign(animalId, intervalStart, heartRate, temperature, sampleCount);
        return summary;
    }

    /**
     * Rebuilds a summary from its persisted state.
     */
    public static TelemetrySummary reconstitute(
            Long id,
            AnimalId animalId,
            Instant intervalStart,
            MetricStats heartRate,
            MetricStats temperature,
            int sampleCount
    ) {
        if (id == null || id <= 0L) {
            throw new IllegalArgumentException("Invalid telemetry summary id");
        }
        var summary = of(animalId, intervalStart, heartRate, temperature, sampleCount);
        summary.id = id;
        return summary;
    }

    /**
     * Folds another summary of the same animal and interval into this one: averages weighted by sample count, max of
     * maxima and min of minima. Used when an interval is flushed early (critical anomaly) and closed again later.
     *
     * @param other summary of the same animal and interval
     * @throws IllegalArgumentException when the animal or the interval differ
     */
    public void merge(TelemetrySummary other) {
        Objects.requireNonNull(other, "Summary to merge cannot be null");
        if (!animalId.equals(other.animalId) || !intervalStart.equals(other.intervalStart)) {
            throw new IllegalArgumentException("Only summaries of the same animal and interval can be merged");
        }
        this.heartRate = MetricStats.combine(heartRate, sampleCount, other.heartRate, other.sampleCount);
        this.temperature = MetricStats.combine(temperature, sampleCount, other.temperature, other.sampleCount);
        this.sampleCount = sampleCount + other.sampleCount;
    }

    private void assign(AnimalId animalId, Instant intervalStart, MetricStats heartRate, MetricStats temperature,
                        int sampleCount) {
        this.animalId = Objects.requireNonNull(animalId, "Animal id cannot be null");
        this.intervalStart = Objects.requireNonNull(intervalStart, "Interval start cannot be null");
        this.heartRate = Objects.requireNonNull(heartRate, "Heart rate stats cannot be null");
        this.temperature = Objects.requireNonNull(temperature, "Temperature stats cannot be null");
        if (sampleCount <= 0) {
            throw new IllegalArgumentException("A telemetry summary needs at least one sample");
        }
        this.sampleCount = sampleCount;
    }

    public Long getId() {
        return id;
    }

    public AnimalId getAnimalId() {
        return animalId;
    }

    public Instant getIntervalStart() {
        return intervalStart;
    }

    public MetricStats getHeartRate() {
        return heartRate;
    }

    public MetricStats getTemperature() {
        return temperature;
    }

    public int getSampleCount() {
        return sampleCount;
    }
}
