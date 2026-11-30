package com.vantara.platform.iot.interfaces.rest.resources;

/**
 * Accepted demo scenario. It lasts {@code iot.simulation.scenario-ticks} readings (about two minutes by default).
 *
 * @param animalId animal with the simulated collar
 * @param scenario forced scenario
 */
public record SimulationResource(String animalId, String scenario) {
}
