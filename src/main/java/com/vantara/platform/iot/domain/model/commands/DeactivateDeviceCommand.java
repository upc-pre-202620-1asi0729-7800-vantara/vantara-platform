package com.vantara.platform.iot.domain.model.commands;

import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.RancherId;

import java.util.Objects;

/**
 * Removes the IoT collar of an animal of the rancher.
 *
 * @param rancherId rancher that requests it (must own the animal)
 * @param animalId  animal whose collar is removed
 */
public record DeactivateDeviceCommand(RancherId rancherId, AnimalId animalId) {
    public DeactivateDeviceCommand {
        Objects.requireNonNull(rancherId, "Rancher id cannot be null");
        Objects.requireNonNull(animalId, "Animal id cannot be null");
    }
}
