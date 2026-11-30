
package com.vantara.platform.veterinaryandhealth.infrastructure.persistence.jpa.adapters;

import com.vantara.platform.veterinaryandhealth.domain.model.aggregates.IotCare;
import com.vantara.platform.veterinaryandhealth.domain.repositories.IotCareRepository;
import com.vantara.platform.veterinaryandhealth.infrastructure.persistence.jpa.entities.IotCarePersistenceEntity;
import com.vantara.platform.veterinaryandhealth.infrastructure.persistence.jpa.repositories.IotCarePersistenceRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class IotCareRepositoryImpl implements IotCareRepository {

    private final IotCarePersistenceRepository persistenceRepository;

    public IotCareRepositoryImpl(
            IotCarePersistenceRepository persistenceRepository) {
        this.persistenceRepository = persistenceRepository;
    }

    @Override
    public IotCare save(IotCare iotCare) {
        IotCarePersistenceEntity entity = toEntity(iotCare);

        IotCarePersistenceEntity saved =
                persistenceRepository.save(entity);

        return toDomain(saved);
    }

    @Override
    public Optional<IotCare> findByAnomalyIdAndRancherId(
            Long anomalyId,
            Long rancherId) {

        return persistenceRepository
                .findByAnomalyIdAndRancherId(anomalyId, rancherId)
                .map(this::toDomain);
    }

    @Override
    public Optional<IotCare> findByAnomalyIdAndRancherIdForUpdate(
            Long anomalyId,
            Long rancherId) {

        return persistenceRepository
                .findByAnomalyIdAndRancherIdForUpdate(anomalyId, rancherId)
                .map(this::toDomain);
    }

    @Override
    public List<IotCare> findAllByRancherIdAndStatus(
            Long rancherId,
            String status) {

        return persistenceRepository
                .findAllByRancherIdAndStatusOrderByDetectedAtDesc(
                        rancherId,
                        status
                )
                .stream()
                .map(this::toDomain)
                .toList();
    }

    private IotCare toDomain(IotCarePersistenceEntity entity) {
        return IotCare.reconstitute(
                entity.getAnomalyId(),
                entity.getAnimalId(),
                entity.getRancherId(),
                entity.getDetectedAt(),
                entity.getStatus(),
                entity.getAppointmentId()
        );
    }

    private IotCarePersistenceEntity toEntity(IotCare iotCare) {
        IotCarePersistenceEntity entity =
                new IotCarePersistenceEntity();

        entity.setAnomalyId(iotCare.getAnomalyId());
        entity.setAnimalId(iotCare.getAnimalId());
        entity.setRancherId(iotCare.getRancherId());
        entity.setDetectedAt(iotCare.getDetectedAt());
        entity.setStatus(iotCare.getStatus());
        entity.setAppointmentId(iotCare.getAppointmentId());

        return entity;
    }
}
