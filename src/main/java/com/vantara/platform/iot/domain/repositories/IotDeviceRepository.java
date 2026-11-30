package com.vantara.platform.iot.domain.repositories;

import com.vantara.platform.iot.domain.model.aggregates.IotDevice;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.RancherId;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Domain repository contract for {@link IotDevice} aggregates. There is at most one collar per animal.
 */
public interface IotDeviceRepository {

    IotDevice save(IotDevice device);

    Optional<IotDevice> findByAnimalId(AnimalId animalId);

    /** Serializes ingestion for this animal until the current transaction completes. */
    Optional<IotDevice> lockByAnimalId(AnimalId animalId);

    /**
     * @return the collars of the given animals, active or not
     */
    List<IotDevice> findAllByAnimalIds(Collection<AnimalId> animalIds);

    /**
     * @return the collars of a rancher, active or not
     */
    List<IotDevice> findAllByRancherId(RancherId rancherId);

    /**
     * @return every active collar
     */
    List<IotDevice> findAllActive();
}
