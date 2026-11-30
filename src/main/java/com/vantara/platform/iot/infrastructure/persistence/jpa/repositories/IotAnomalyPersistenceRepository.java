package com.vantara.platform.iot.infrastructure.persistence.jpa.repositories;

import com.vantara.platform.iot.domain.model.valueobjects.AnomalySeverity;
import com.vantara.platform.iot.infrastructure.persistence.jpa.entities.IotAnomalyPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

/**
 * Spring Data repository for anomaly episode persistence entities.
 */
@Repository
public interface IotAnomalyPersistenceRepository extends JpaRepository<IotAnomalyPersistenceEntity, Long> {

    List<IotAnomalyPersistenceEntity> findAllByAnimalIdAndResolvedAtIsNull(String animalId);

    List<IotAnomalyPersistenceEntity> findAllByResolvedAtIsNull();

    @Query("""
            select a from IotAnomalyPersistenceEntity a
            where a.animalId in :animalIds
              and a.detectedAt >= :from
              and a.detectedAt <= :to
              and (:severity is null or a.severity = :severity)
            order by a.detectedAt desc, a.id desc
            """)
    List<IotAnomalyPersistenceEntity> search(
            @Param("animalIds") Collection<String> animalIds,
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("severity") AnomalySeverity severity);
}
