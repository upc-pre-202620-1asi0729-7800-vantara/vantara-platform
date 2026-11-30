package com.vantara.platform.iot.domain.repositories;

import com.vantara.platform.iot.domain.model.aggregates.IotAnomaly;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.AnomalySeverity;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

/**
 * Domain repository contract for {@link IotAnomaly} aggregates.
 */
public interface IotAnomalyRepository {

    /**
     * Saves the episode and publishes the domain events it recorded.
     */
    IotAnomaly save(IotAnomaly anomaly);

    /**
     * @return the open episodes of an animal
     */
    List<IotAnomaly> findAllOpenByAnimalId(AnimalId animalId);

    /**
     * @return every open episode
     */
    List<IotAnomaly> findAllOpen();

    /**
     * @param animalIds animals to include
     * @param from      detected at or after, or {@code null}
     * @param to        detected at or before, or {@code null}
     * @param severity  only this severity, or {@code null}
     * @return matching episodes, newest first
     */
    List<IotAnomaly> search(Collection<AnimalId> animalIds, Instant from, Instant to, AnomalySeverity severity);
}
