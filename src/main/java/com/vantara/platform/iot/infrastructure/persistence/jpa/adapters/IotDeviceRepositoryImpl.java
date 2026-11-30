package com.vantara.platform.iot.infrastructure.persistence.jpa.adapters;

import com.vantara.platform.iot.domain.model.aggregates.IotDevice;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.RancherId;
import com.vantara.platform.iot.domain.repositories.IotDeviceRepository;
import com.vantara.platform.iot.infrastructure.persistence.jpa.assemblers.IotDevicePersistenceAssembler;
import com.vantara.platform.iot.infrastructure.persistence.jpa.entities.IotDevicePersistenceEntity;
import com.vantara.platform.iot.infrastructure.persistence.jpa.repositories.IotDevicePersistenceRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repository adapter that bridges the IoT collar domain port with Spring Data JPA.
 */
@Repository
public class IotDeviceRepositoryImpl implements IotDeviceRepository {

    private final IotDevicePersistenceRepository persistenceRepository;

    public IotDeviceRepositoryImpl(IotDevicePersistenceRepository persistenceRepository) {
        this.persistenceRepository = persistenceRepository;
    }

    @Override
    public IotDevice save(IotDevice device) {
        var entity = IotDevicePersistenceAssembler.toPersistenceFromDomain(device);
        return IotDevicePersistenceAssembler.toDomainFromPersistence(persistenceRepository.save(entity));
    }

    @Override
    public Optional<IotDevice> findByAnimalId(AnimalId animalId) {
        return persistenceRepository.findByAnimalId(animalId.animalId()).map(IotDevicePersistenceAssembler::toDomainFromPersistence);
    }

    @Override
    public Optional<IotDevice> lockByAnimalId(AnimalId animalId) {
        return persistenceRepository.findLockedByAnimalId(animalId.animalId()).map(IotDevicePersistenceAssembler::toDomainFromPersistence);
    }

    @Override
    public List<IotDevice> findAllByAnimalIds(Collection<AnimalId> animalIds) {
        if (animalIds.isEmpty()) {
            return List.of();
        }
        return toDomain(persistenceRepository.findAllByAnimalIdIn(animalIds.stream().map(AnimalId::animalId).toList()));
    }

    @Override
    public List<IotDevice> findAllByRancherId(RancherId rancherId) {
        return toDomain(persistenceRepository.findAllByRancherIdOrderBySerialAsc(rancherId.rancherId()));
    }

    @Override
    public List<IotDevice> findAllActive() {
        return toDomain(persistenceRepository.findAllByActiveTrue());
    }

    private static List<IotDevice> toDomain(List<IotDevicePersistenceEntity> entities) {
        return entities.stream().map(IotDevicePersistenceAssembler::toDomainFromPersistence).toList();
    }
}
