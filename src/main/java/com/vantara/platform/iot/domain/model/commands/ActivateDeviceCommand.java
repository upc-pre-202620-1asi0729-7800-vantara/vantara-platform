package com.vantara.platform.iot.domain.model.commands;

import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.RancherId;

import java.util.Objects;

/**
 * Activates the IoT collar of an animal of the rancher. Idempotent: an active collar stays as it is.
 *
 * @param rancherId rancher that requests it (must own the animal)
 * @param animalId  animal that gets the collar
 */
public record ActivateDeviceCommand(RancherId rancherId, AnimalId animalId) {
    public ActivateDeviceCommand {
        Objects.requireNonNull(rancherId, "Rancher id cannot be null");
        Objects.requireNonNull(animalId, "Animal id cannot be null");
    }
}
