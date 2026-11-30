package com.vantara.platform.iot.infrastructure.persistence.jpa.adapters;

import com.vantara.platform.iot.domain.model.aggregates.IotAnomaly;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.AnomalySeverity;
import com.vantara.platform.iot.domain.repositories.IotAnomalyRepository;
import com.vantara.platform.iot.infrastructure.persistence.jpa.assemblers.IotAnomalyPersistenceAssembler;
import com.vantara.platform.iot.infrastructure.persistence.jpa.entities.IotAnomalyPersistenceEntity;
import com.vantara.platform.iot.infrastructure.persistence.jpa.repositories.IotAnomalyPersistenceRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Repository adapter that bridges the anomaly episode domain port with Spring Data JPA.
 *
 * <p>It is also the event-publishing boundary: after saving, the domain events recorded by the episode are published
 * and cleared. For a new episode the "anomaly detected" event is recorded once the identifier exists.</p>
 */
@Repository
public class IotAnomalyRepositoryImpl implements IotAnomalyRepository {

    private static final Duration OPEN_END_MARGIN = Duration.ofDays(1);

    private final IotAnomalyPersistenceRepository persistenceRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public IotAnomalyRepositoryImpl(
            IotAnomalyPersistenceRepository persistenceRepository,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.persistenceRepository = persistenceRepository;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Override
    public IotAnomaly save(IotAnomaly anomaly) {
        boolean isNew = anomaly.getId() == null;
        var savedEntity = persistenceRepository.save(IotAnomalyPersistenceAssembler.toPersistenceFromDomain(anomaly));
        var saved = IotAnomalyPersistenceAssembler.toDomainFromPersistence(savedEntity);

        var events = new ArrayList<>(anomaly.domainEvents());
        anomaly.clearDomainEvents();
        if (isNew) {
            saved.onOpened(clock.instant());
            events.addAll(saved.domainEvents());
            saved.clearDomainEvents();
        }
        events.forEach(eventPublisher::publishEvent);
        return saved;
    }

    @Override
    public List<IotAnomaly> findAllOpenByAnimalId(AnimalId animalId) {
        return toDomain(persistenceRepository.findAllByAnimalIdAndResolvedAtIsNull(animalId.animalId()));
    }

    @Override
    public List<IotAnomaly> findAllOpen() {
        return toDomain(persistenceRepository.findAllByResolvedAtIsNull());
    }

    @Override
    public List<IotAnomaly> search(Collection<AnimalId> animalIds, Instant from, Instant to, AnomalySeverity severity) {
        if (animalIds.isEmpty()) {
            return List.of();
        }
        var start = from != null ? from : Instant.EPOCH;
        var end = to != null ? to : clock.instant().plus(OPEN_END_MARGIN);
        return toDomain(persistenceRepository.search(
                animalIds.stream().map(AnimalId::animalId).toList(), start, end, severity));
    }

    private static List<IotAnomaly> toDomain(List<IotAnomalyPersistenceEntity> entities) {
        return entities.stream().map(IotAnomalyPersistenceAssembler::toDomainFromPersistence).toList();
    }
}
