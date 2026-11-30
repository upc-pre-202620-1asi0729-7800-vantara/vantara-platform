package com.vantara.platform.iot.infrastructure.persistence.jpa.repositories;

import com.vantara.platform.iot.infrastructure.persistence.jpa.entities.IotDevicePersistenceEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data repository for IoT collar persistence entities.
 */
@Repository
public interface IotDevicePersistenceRepository extends JpaRepository<IotDevicePersistenceEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<IotDevicePersistenceEntity> findLockedByAnimalId(String animalId);

    Optional<IotDevicePersistenceEntity> findByAnimalId(String animalId);

    List<IotDevicePersistenceEntity> findAllByAnimalIdIn(Collection<String> animalIds);

    List<IotDevicePersistenceEntity> findAllByRancherIdOrderBySerialAsc(String rancherId);

    List<IotDevicePersistenceEntity> findAllByActiveTrue();
}
