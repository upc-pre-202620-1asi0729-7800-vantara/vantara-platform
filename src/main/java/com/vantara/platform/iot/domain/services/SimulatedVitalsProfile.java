package com.vantara.platform.iot.domain.services;

import com.vantara.platform.iot.domain.model.valueobjects.AgeGroup;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.BodyTemperature;
import com.vantara.platform.iot.domain.model.valueobjects.DeviceStatus;
import com.vantara.platform.iot.domain.model.valueobjects.DeviceTelemetry;
import com.vantara.platform.iot.domain.model.valueobjects.HeartRate;
import com.vantara.platform.iot.domain.model.valueobjects.SimulationScenario;
import com.vantara.platform.iot.domain.model.valueobjects.VitalReading;
import com.vantara.platform.iot.domain.model.valueobjects.VitalThresholds;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Generates simulated collar data: a base per animal derived deterministically from its id, a smooth wave and noise.
 * Scenarios push the values beyond the critical limits of the animal's age group.
 *
 * <p>Base values: adult pulse 54-68 bpm, calf pulse 92-102 bpm, temperature 38.3-38.7 °C.</p>
 */
public class SimulatedVitalsProfile {

    private static final int MIN_BATTERY = 5;

    /**
     * @param animalId animal wearing the collar
     * @param ageGroup age group of the animal
     * @param at       instant of the sample
     * @param scenario forced scenario, or {@code null}
     * @param random   source of noise
     * @return the reading, or empty when the collar does not transmit ({@link SimulationScenario#NO_SIGNAL})
     */
    public Optional<VitalReading> sample(AnimalId animalId, AgeGroup ageGroup, Instant at,
                                         SimulationScenario scenario, RandomGenerator random) {
        if (scenario == SimulationScenario.NO_SIGNAL) {
            return Optional.empty();
        }
        int seed = animalId.animalId().hashCode();
        double baseHeartRate = ageGroup == AgeGroup.CALF ? 92 + Math.floorMod(seed, 11) : 54 + Math.floorMod(seed, 15);
        double baseTemperature = 38.3 + Math.floorMod(seed >> 4, 5) * 0.1;
        double phase = Math.floorMod(seed >> 8, 628) / 100.0;
        double wave = Math.sin(at.getEpochSecond() / 20.0 + phase);

        double heartRate = baseHeartRate + wave * 3 + (random.nextDouble() - 0.5) * 4;
        double temperature = baseTemperature + wave * 0.1 + (random.nextDouble() - 0.5) * 0.1;

        var thresholds = VitalThresholds.forAgeGroup(ageGroup);
        if (scenario == SimulationScenario.TACHYCARDIA) {
            heartRate = thresholds.heartRate().criticalMax() + 6 + random.nextDouble() * 8;
        } else if (scenario == SimulationScenario.FEVER) {
            temperature = thresholds.temperature().criticalMax() + 0.3 + random.nextDouble() * 0.4;
            heartRate += 14;
        }

        int beats = (int) Math.clamp(Math.round(heartRate), HeartRate.MIN, HeartRate.MAX);
        double celsius = Math.clamp(temperature, BodyTemperature.MIN, BodyTemperature.MAX);
        return Optional.of(new VitalReading(animalId, new HeartRate(beats), new BodyTemperature(celsius), at));
    }

    /**
     * Simulated connection data: the battery drops 1 % per hour since activation (never below 5 %) and the signal
     * varies between 70 and 100. A collar in {@link SimulationScenario#NO_SIGNAL} is offline with no signal.
     *
     * @return telemetry whose {@code lastSeenAt} is {@code at} when online and {@code null} when offline
     */
    public DeviceTelemetry telemetry(Instant activatedAt, Instant at, SimulationScenario scenario, RandomGenerator random) {
        long hours = Math.max(0, Duration.between(activatedAt, at).toHours());
        int battery = (int) Math.max(MIN_BATTERY, 100 - hours);
        if (scenario == SimulationScenario.NO_SIGNAL) {
            return new DeviceTelemetry(DeviceStatus.OFFLINE, battery, 0, null);
        }
        int signal = 70 + random.nextInt(31);
        return new DeviceTelemetry(DeviceStatus.ONLINE, battery, signal, at);
    }
}
