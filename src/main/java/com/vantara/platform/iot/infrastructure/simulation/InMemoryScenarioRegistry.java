package com.vantara.platform.iot.infrastructure.simulation;

import com.vantara.platform.iot.application.internal.outboundservices.simulation.ScenarioRegistry;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.SimulationScenario;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory implementation of {@link ScenarioRegistry}. Scenarios are demo data and are lost on restart.
 */
@Component
public class InMemoryScenarioRegistry implements ScenarioRegistry {

    private final Map<AnimalId, Running> running = new HashMap<>();

    @Override
    public synchronized void trigger(AnimalId animalId, SimulationScenario scenario, int readings) {
        if (readings < 1) {
            throw new IllegalArgumentException("A scenario lasts at least one reading");
        }
        running.put(animalId, new Running(scenario, readings));
    }

    @Override
    public synchronized Optional<SimulationScenario> consume(AnimalId animalId) {
        var current = running.get(animalId);
        if (current == null) {
            return Optional.empty();
        }
        if (current.remaining <= 1) {
            running.remove(animalId);
        } else {
            running.put(animalId, new Running(current.scenario, current.remaining - 1));
        }
        return Optional.of(current.scenario);
    }

    @Override
    public synchronized void cancel(AnimalId animalId) {
        running.remove(animalId);
    }

    private record Running(SimulationScenario scenario, int remaining) {
    }
}
