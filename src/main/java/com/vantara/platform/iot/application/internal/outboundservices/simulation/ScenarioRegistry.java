package com.vantara.platform.iot.application.internal.outboundservices.simulation;

import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.SimulationScenario;

import java.util.Optional;

/**
 * Demo scenarios forced on simulated collars, kept in memory.
 */
public interface ScenarioRegistry {

    /**
     * Forces a scenario on the collar of an animal for a number of readings, replacing any running one.
     */
    void trigger(AnimalId animalId, SimulationScenario scenario, int readings);

    /**
     * Returns the scenario that applies to the next reading of the animal and consumes one reading of it.
     *
     * @return the running scenario, or empty when none applies
     */
    Optional<SimulationScenario> consume(AnimalId animalId);

    /**
     * Cancels the running scenario of the animal, if any.
     */
    void cancel(AnimalId animalId);
}
