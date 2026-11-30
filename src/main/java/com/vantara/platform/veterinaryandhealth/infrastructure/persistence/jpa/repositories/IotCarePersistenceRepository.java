
package com.vantara.platform.veterinaryandhealth.infrastructure.persistence.jpa.repositories;

import com.vantara.platform.veterinaryandhealth.infrastructure.persistence.jpa.entities.IotCarePersistenceEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface IotCarePersistenceRepository
        extends JpaRepository<IotCarePersistenceEntity, Long> {

    List<IotCarePersistenceEntity> findAllByRancherIdAndStatusOrderByDetectedAtDesc(
            Long rancherId,
            String status
    );

    Optional<IotCarePersistenceEntity> findByAnomalyIdAndRancherId(
            Long anomalyId,
            Long rancherId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT c
            FROM IotCarePersistenceEntity c
            WHERE c.anomalyId = :anomalyId
            AND c.rancherId = :rancherId
            """)
    Optional<IotCarePersistenceEntity> findByAnomalyIdAndRancherIdForUpdate(
            @Param("anomalyId") Long anomalyId,
            @Param("rancherId") Long rancherId
    );
}
