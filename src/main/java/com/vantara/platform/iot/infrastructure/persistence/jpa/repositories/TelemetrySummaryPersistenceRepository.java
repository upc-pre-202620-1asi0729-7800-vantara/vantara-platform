package com.vantara.platform.iot.infrastructure.persistence.jpa.repositories;

import com.vantara.platform.iot.infrastructure.persistence.jpa.entities.TelemetrySummaryPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data repository for telemetry summary persistence entities.
 */
@Repository
public interface TelemetrySummaryPersistenceRepository extends JpaRepository<TelemetrySummaryPersistenceEntity, Long> {

    Optional<TelemetrySummaryPersistenceEntity> findByAnimalIdAndIntervalStart(String animalId, Instant intervalStart);

    List<TelemetrySummaryPersistenceEntity>
    findAllByAnimalIdInAndIntervalStartGreaterThanEqualAndIntervalStartLessThanOrderByIntervalStartAsc(
            Collection<String> animalIds, Instant from, Instant to);

    @Modifying
    @Query("delete from TelemetrySummaryPersistenceEntity s where s.intervalStart < :instant")
    int deleteAllStartedBefore(@Param("instant") Instant instant);
}
