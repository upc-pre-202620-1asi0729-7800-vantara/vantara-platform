package com.vantara.platform.iot.infrastructure.persistence.jpa.assemblers;

import com.vantara.platform.iot.domain.model.aggregates.IotAnomaly;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.RancherId;
import com.vantara.platform.iot.infrastructure.persistence.jpa.entities.IotAnomalyPersistenceEntity;

/**
 * Translates the anomaly episode aggregate to and from its JPA persistence entity.
 */
public final class IotAnomalyPersistenceAssembler {

    private IotAnomalyPersistenceAssembler() {
    }

    public static IotAnomalyPersistenceEntity toPersistenceFromDomain(IotAnomaly anomaly) {
        var entity = new IotAnomalyPersistenceEntity();
        entity.setId(anomaly.getId());
        entity.setAnimalId(anomaly.getAnimalId().animalId());
        entity.setRancherId(anomaly.getRancherId().rancherId());
        entity.setType(anomaly.getType());
        entity.setSeverity(anomaly.getSeverity());
        entity.setPeakValue(anomaly.getPeakValue());
        entity.setDetectedAt(anomaly.getDetectedAt());
        entity.setResolvedAt(anomaly.getResolvedAt());
        return entity;
    }

    public static IotAnomaly toDomainFromPersistence(IotAnomalyPersistenceEntity entity) {
        return IotAnomaly.reconstitute(
                entity.getId(),
                new AnimalId(entity.getAnimalId()),
                new RancherId(entity.getRancherId()),
                entity.getType(),
                entity.getSeverity(),
                entity.getPeakValue(),
                entity.getDetectedAt(),
                entity.getResolvedAt());
    }
}
