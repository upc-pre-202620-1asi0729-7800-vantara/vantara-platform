package com.vantara.platform.iot.infrastructure.persistence.jpa.adapters;

import com.vantara.platform.iot.domain.model.aggregates.TelemetrySummary;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.repositories.TelemetrySummaryRepository;
import com.vantara.platform.iot.infrastructure.persistence.jpa.assemblers.TelemetrySummaryPersistenceAssembler;
import com.vantara.platform.iot.infrastructure.persistence.jpa.repositories.TelemetrySummaryPersistenceRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

/**
 * Repository adapter that bridges the telemetry summary domain port with Spring Data JPA.
 *
 * <p>The upsert reads the row of the same animal and interval and merges into it; the unique index on
 * {@code (animal_id, interval_start)} rejects any concurrent duplicate.</p>
 */
@Repository
public class TelemetrySummaryRepositoryImpl implements TelemetrySummaryRepository {

    private final TelemetrySummaryPersistenceRepository persistenceRepository;

    public TelemetrySummaryRepositoryImpl(TelemetrySummaryPersistenceRepository persistenceRepository) {
        this.persistenceRepository = persistenceRepository;
    }

    @Override
    @Transactional
    public TelemetrySummary upsert(TelemetrySummary summary) {
        var existing = persistenceRepository.findByAnimalIdAndIntervalStart(
                summary.getAnimalId().animalId(), summary.getIntervalStart());
        if (existing.isEmpty()) {
            var entity = TelemetrySummaryPersistenceAssembler.toPersistenceFromDomain(summary, null);
            return TelemetrySummaryPersistenceAssembler.toDomainFromPersistence(persistenceRepository.save(entity));
        }
        var stored = existing.get();
        var merged = TelemetrySummaryPersistenceAssembler.toDomainFromPersistence(stored);
        merged.merge(summary);
        TelemetrySummaryPersistenceAssembler.toPersistenceFromDomain(merged, stored);
        return TelemetrySummaryPersistenceAssembler.toDomainFromPersistence(persistenceRepository.save(stored));
    }

    @Override
    public List<TelemetrySummary> findAllByAnimalIdsAndIntervalStartBetween(
            Collection<AnimalId> animalIds, Instant from, Instant to) {
        if (animalIds.isEmpty()) {
            return List.of();
        }
        return persistenceRepository
                .findAllByAnimalIdInAndIntervalStartGreaterThanEqualAndIntervalStartLessThanOrderByIntervalStartAsc(
                        animalIds.stream().map(AnimalId::animalId).toList(), from, to)
                .stream()
                .map(TelemetrySummaryPersistenceAssembler::toDomainFromPersistence)
                .toList();
    }

    @Override
    @Transactional
    public long deleteAllStartedBefore(Instant instant) {
        return persistenceRepository.deleteAllStartedBefore(instant);
    }
}
