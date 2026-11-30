package com.vantara.platform.iot.domain.services;

import com.vantara.platform.iot.domain.model.aggregates.TelemetrySummary;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.MetricStats;
import com.vantara.platform.iot.domain.model.valueobjects.VitalReading;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Accumulates the live readings of each animal into the open interval and produces a {@link TelemetrySummary} when
 * the interval closes. Intervals are aligned to multiples of their length in UTC, independent of the server zone.
 *
 * <p>Not thread-safe: the caller serializes the calls.</p>
 */
public class SummaryAccumulator {

    private final Duration interval;
    private final Map<AnimalId, OpenInterval> open = new HashMap<>();

    /**
     * @param interval length of a summary interval (5 minutes in the contract)
     */
    public SummaryAccumulator(Duration interval) {
        Objects.requireNonNull(interval, "Interval cannot be null");
        if (interval.isNegative() || interval.isZero()) {
            throw new IllegalArgumentException("The summary interval must be positive");
        }
        this.interval = interval;
    }

    /**
     * @return the start of the interval that contains the instant
     */
    public Instant intervalStartOf(Instant instant) {
        long length = interval.toMillis();
        return Instant.ofEpochMilli(Math.floorDiv(instant.toEpochMilli(), length) * length);
    }

    /**
     * Adds a reading to the open interval of its animal.
     *
     * @return the summary of the previous interval when the reading starts a new one
     */
    public Optional<TelemetrySummary> add(VitalReading reading) {
        var start = intervalStartOf(reading.recordedAt());
        var current = open.get(reading.animalId());
        Optional<TelemetrySummary> closed = Optional.empty();
        if (current != null && !current.start.equals(start)) {
            closed = Optional.of(current.toSummary(reading.animalId()));
            current = null;
        }
        if (current == null) {
            current = new OpenInterval(start);
            open.put(reading.animalId(), current);
        }
        current.add(reading);
        return closed;
    }

    /**
     * Closes every interval that ended at or before {@code now}.
     */
    public List<TelemetrySummary> closeEndedBy(Instant now) {
        var closed = new ArrayList<TelemetrySummary>();
        var iterator = open.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            if (!entry.getValue().start.plus(interval).isAfter(now)) {
                closed.add(entry.getValue().toSummary(entry.getKey()));
                iterator.remove();
            }
        }
        return closed;
    }

    /**
     * Closes the open interval of one animal now (partial summary; later summaries of the same interval are merged).
     */
    public Optional<TelemetrySummary> close(AnimalId animalId) {
        return Optional.ofNullable(open.remove(animalId)).map(current -> current.toSummary(animalId));
    }

    /**
     * Closes every open interval, for example on shutdown.
     */
    public List<TelemetrySummary> closeAll() {
        var closed = new ArrayList<TelemetrySummary>(open.size());
        open.forEach((animalId, current) -> closed.add(current.toSummary(animalId)));
        open.clear();
        return closed;
    }

    /**
     * @return the partial summary of the open interval of the animal, without closing it
     */
    public Optional<TelemetrySummary> peek(AnimalId animalId) {
        return Optional.ofNullable(open.get(animalId)).map(current -> current.toSummary(animalId));
    }

    private static final class OpenInterval {
        private final Instant start;
        private int count;
        private double heartRateSum;
        private double heartRateMax = Double.NEGATIVE_INFINITY;
        private double heartRateMin = Double.POSITIVE_INFINITY;
        private double temperatureSum;
        private double temperatureMax = Double.NEGATIVE_INFINITY;
        private double temperatureMin = Double.POSITIVE_INFINITY;

        private OpenInterval(Instant start) {
            this.start = start;
        }

        private void add(VitalReading reading) {
            double heartRate = reading.heartRate().beatsPerMinute();
            double temperature = reading.temperature().celsius();
            count++;
            heartRateSum += heartRate;
            heartRateMax = Math.max(heartRateMax, heartRate);
            heartRateMin = Math.min(heartRateMin, heartRate);
            temperatureSum += temperature;
            temperatureMax = Math.max(temperatureMax, temperature);
            temperatureMin = Math.min(temperatureMin, temperature);
        }

        private TelemetrySummary toSummary(AnimalId animalId) {
            return TelemetrySummary.of(
                    animalId,
                    start,
                    new MetricStats(heartRateSum / count, heartRateMax, heartRateMin),
                    new MetricStats(temperatureSum / count, temperatureMax, temperatureMin),
                    count);
        }
    }
}
