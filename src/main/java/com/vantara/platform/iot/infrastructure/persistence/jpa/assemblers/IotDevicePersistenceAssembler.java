package com.vantara.platform.iot.infrastructure.persistence.jpa.assemblers;

import com.vantara.platform.iot.domain.model.aggregates.IotDevice;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.RancherId;
import com.vantara.platform.iot.infrastructure.persistence.jpa.entities.IotDevicePersistenceEntity;

/**
 * Translates the IoT collar aggregate to and from its JPA persistence entity.
 */
public final class IotDevicePersistenceAssembler {

    private IotDevicePersistenceAssembler() {
    }

    public static IotDevicePersistenceEntity toPersistenceFromDomain(IotDevice device) {
        var entity = new IotDevicePersistenceEntity();
        entity.setId(device.getId());
        entity.setAnimalId(device.getAnimalId().animalId());
        entity.setRancherId(device.getRancherId().rancherId());
        entity.setSerial(device.getSerial());
        entity.setActive(device.isActive());
        entity.setStatus(device.getStatus());
        entity.setBattery(device.getBattery());
        entity.setSignal(device.getSignal());
        entity.setLastSeenAt(device.getLastSeenAt());
        entity.setActivatedAt(device.getActivatedAt());
        entity.setDeactivatedAt(device.getDeactivatedAt());
        return entity;
    }

    public static IotDevice toDomainFromPersistence(IotDevicePersistenceEntity entity) {
        return IotDevice.reconstitute(
                entity.getId(),
                new AnimalId(entity.getAnimalId()),
                new RancherId(entity.getRancherId()),
                entity.getSerial(),
                entity.isActive(),
                entity.getStatus(),
                entity.getBattery(),
                entity.getSignal(),
                entity.getLastSeenAt(),
                entity.getActivatedAt(),
                entity.getDeactivatedAt());
    }
}
