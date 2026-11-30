package com.vantara.platform.iot.infrastructure.live;

import com.vantara.platform.iot.application.internal.configuration.IotProperties;
import com.vantara.platform.iot.application.internal.outboundservices.live.LiveVitalsStore;
import com.vantara.platform.iot.domain.model.aggregates.TelemetrySummary;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.DeviceTelemetry;
import com.vantara.platform.iot.domain.model.valueobjects.VitalReading;
import com.vantara.platform.iot.domain.services.SummaryAccumulator;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory implementation of {@link LiveVitalsStore}: a ring buffer of the latest readings per animal, the open
 * summary intervals and the live connection data. It holds no persistent state.
 *
 * <p>Every method is synchronized: the simulation writes while REST requests read.</p>
 */
@Component
public class LiveVitalsBuffer implements LiveVitalsStore {

    private final int capacity;
    private final SummaryAccumulator accumulator;
    private final Map<AnimalId, ArrayDeque<VitalReading>> series = new HashMap<>();
    private final Map<AnimalId, DeviceTelemetry> telemetry = new HashMap<>();

    public LiveVitalsBuffer(IotProperties properties) {
        this.capacity = properties.live().bufferSize();
        this.accumulator = new SummaryAccumulator(properties.summary().interval());
    }

    @Override
    public synchronized Optional<TelemetrySummary> append(VitalReading reading) {
        var buffer = series.computeIfAbsent(reading.animalId(), id -> new ArrayDeque<>(capacity));
        if (buffer.size() == capacity) {
            buffer.removeFirst();
        }
        buffer.addLast(reading);
        return accumulator.add(reading);
    }

    @Override
    public synchronized List<VitalReading> series(AnimalId animalId) {
        var buffer = series.get(animalId);
        return buffer == null ? List.of() : List.copyOf(buffer);
    }

    @Override
    public synchronized Optional<VitalReading> latest(AnimalId animalId) {
        var buffer = series.get(animalId);
        return buffer == null || buffer.isEmpty() ? Optional.empty() : Optional.of(buffer.getLast());
    }

    @Override
    public synchronized void updateTelemetry(AnimalId animalId, DeviceTelemetry value) {
        telemetry.put(animalId, value);
    }

    @Override
    public synchronized Optional<DeviceTelemetry> telemetry(AnimalId animalId) {
        return Optional.ofNullable(telemetry.get(animalId));
    }

    @Override
    public synchronized Optional<TelemetrySummary> openSummary(AnimalId animalId) {
        return accumulator.peek(animalId);
    }

    @Override
    public synchronized Optional<TelemetrySummary> closeOpenInterval(AnimalId animalId) {
        return accumulator.close(animalId);
    }

    @Override
    public synchronized List<TelemetrySummary> closeEndedBy(Instant now) {
        return accumulator.closeEndedBy(now);
    }

    @Override
    public synchronized List<TelemetrySummary> closeAll() {
        return accumulator.closeAll();
    }

    @Override
    public synchronized void clear(AnimalId animalId) {
        series.remove(animalId);
        telemetry.remove(animalId);
        accumulator.close(animalId);
    }
}
