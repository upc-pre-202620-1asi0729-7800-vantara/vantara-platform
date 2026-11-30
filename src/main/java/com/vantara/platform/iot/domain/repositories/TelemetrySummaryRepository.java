package com.vantara.platform.iot.domain.repositories;

import com.vantara.platform.iot.domain.model.aggregates.TelemetrySummary;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

/**
 * Domain repository contract for {@link TelemetrySummary} aggregates.
 */
public interface TelemetrySummaryRepository {

    /**
     * Stores the summary, merging it into the existing one of the same animal and interval when there is one, so a
     * retry or a second flush never duplicates an interval.
     *
     * @return the stored summary
     */
    TelemetrySummary upsert(TelemetrySummary summary);

    /**
     * @return the summaries of the animals whose interval starts in {@code [from, to)}, oldest first
     */
    List<TelemetrySummary> findAllByAnimalIdsAndIntervalStartBetween(
            Collection<AnimalId> animalIds, Instant from, Instant to);

    /**
     * Retention: deletes every summary whose interval started before the given instant.
     *
     * @return how many summaries were deleted
     */
    long deleteAllStartedBefore(Instant instant);
}
