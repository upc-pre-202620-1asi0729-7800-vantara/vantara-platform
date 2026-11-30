package com.vantara.platform.iot.infrastructure.persistence.jpa.assemblers;

import com.vantara.platform.iot.domain.model.aggregates.TelemetrySummary;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.MetricStats;
import com.vantara.platform.iot.infrastructure.persistence.jpa.entities.TelemetrySummaryPersistenceEntity;

/**
 * Translates the telemetry summary aggregate to and from its JPA persistence entity.
 */
public final class TelemetrySummaryPersistenceAssembler {

    private TelemetrySummaryPersistenceAssembler() {
    }

    public static TelemetrySummaryPersistenceEntity toPersistenceFromDomain(
            TelemetrySummary summary, TelemetrySummaryPersistenceEntity target) {
        var entity = target != null ? target : new TelemetrySummaryPersistenceEntity();
        entity.setAnimalId(summary.getAnimalId().animalId());
        entity.setIntervalStart(summary.getIntervalStart());
        entity.setHeartRateAvg(summary.getHeartRate().avg());
        entity.setHeartRateMax(summary.getHeartRate().max());
        entity.setHeartRateMin(summary.getHeartRate().min());
        entity.setTemperatureAvg(summary.getTemperature().avg());
        entity.setTemperatureMax(summary.getTemperature().max());
        entity.setTemperatureMin(summary.getTemperature().min());
        entity.setSampleCount(summary.getSampleCount());
        return entity;
    }

    public static TelemetrySummary toDomainFromPersistence(TelemetrySummaryPersistenceEntity entity) {
        return TelemetrySummary.reconstitute(
                entity.getId(),
                new AnimalId(entity.getAnimalId()),
                entity.getIntervalStart(),
                new MetricStats(entity.getHeartRateAvg(), entity.getHeartRateMax(), entity.getHeartRateMin()),
                new MetricStats(entity.getTemperatureAvg(), entity.getTemperatureMax(), entity.getTemperatureMin()),
                entity.getSampleCount());
    }
}
