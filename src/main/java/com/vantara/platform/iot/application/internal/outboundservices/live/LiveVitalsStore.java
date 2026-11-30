package com.vantara.platform.iot.application.internal.outboundservices.live;

import com.vantara.platform.iot.domain.model.aggregates.TelemetrySummary;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.DeviceTelemetry;
import com.vantara.platform.iot.domain.model.valueobjects.VitalReading;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * In-memory live state of the collars: the latest readings of each animal, the open summary interval and the live
 * connection data. Nothing here is persisted; after a restart it fills again within a few readings.
 *
 * <p>Valid while a single backend instance runs the simulation.</p>
 */
public interface LiveVitalsStore {

    /**
     * Adds a reading to the series and to the open interval of its animal.
     *
     * @return the summary of the previous interval when this reading starts a new one
     */
    Optional<TelemetrySummary> append(VitalReading reading);

    /**
     * @return the latest readings of the animal, oldest first
     */
    List<VitalReading> series(AnimalId animalId);

    Optional<VitalReading> latest(AnimalId animalId);

    void updateTelemetry(AnimalId animalId, DeviceTelemetry telemetry);

    Optional<DeviceTelemetry> telemetry(AnimalId animalId);

    /**
     * @return the partial summary of the open interval, without closing it
     */
    Optional<TelemetrySummary> openSummary(AnimalId animalId);

    /**
     * Closes the open interval of one animal now.
     */
    Optional<TelemetrySummary> closeOpenInterval(AnimalId animalId);

    /**
     * Closes every interval that ended at or before {@code now}.
     */
    List<TelemetrySummary> closeEndedBy(Instant now);

    /**
     * Closes every open interval (shutdown).
     */
    List<TelemetrySummary> closeAll();

    /**
     * Drops the series and the live connection data of the animal. Close its interval first to keep the data.
     */
    void clear(AnimalId animalId);
}
