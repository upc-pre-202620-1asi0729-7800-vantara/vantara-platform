package com.vantara.platform.iot.domain.model.commands;

import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.RancherId;
import com.vantara.platform.iot.domain.model.valueobjects.SimulationScenario;

import java.util.Objects;

/**
 * Forces a demo scenario on the simulated collar of an animal. Only available while the simulation is enabled.
 *
 * @param rancherId rancher that requests it (must own the animal)
 * @param animalId  animal with an active collar
 * @param scenario  scenario to force
 */
public record SimulateScenarioCommand(RancherId rancherId, AnimalId animalId, SimulationScenario scenario) {
    public SimulateScenarioCommand {
        Objects.requireNonNull(rancherId, "Rancher id cannot be null");
        Objects.requireNonNull(animalId, "Animal id cannot be null");
        Objects.requireNonNull(scenario, "Scenario cannot be null");
    }
}
