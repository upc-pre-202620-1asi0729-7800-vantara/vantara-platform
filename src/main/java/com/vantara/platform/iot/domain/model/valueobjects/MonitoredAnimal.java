package com.vantara.platform.iot.domain.model.valueobjects;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Snapshot of a livestock animal with the data IoT needs. It is read through the livestock ACL, never stored.
 *
 * @param animalId  identifier of the animal
 * @param rancherId owner
 * @param earTag    ear tag
 * @param name      name
 * @param lotId     lot, or {@code null}
 * @param lotName   lot name, or {@code null}
 * @param breed     breed, or {@code null}
 * @param birthDate birth date, or {@code null}
 */
public record MonitoredAnimal(
        AnimalId animalId,
        RancherId rancherId,
        String earTag,
        String name,
        String lotId,
        String lotName,
        String breed,
        LocalDate birthDate
) {
    public MonitoredAnimal {
        Objects.requireNonNull(animalId, "Animal id cannot be null");
        Objects.requireNonNull(rancherId, "Rancher id cannot be null");
    }

    public AgeGroup ageGroupOn(LocalDate today) {
        return AgeGroup.of(birthDate, today);
    }
}
