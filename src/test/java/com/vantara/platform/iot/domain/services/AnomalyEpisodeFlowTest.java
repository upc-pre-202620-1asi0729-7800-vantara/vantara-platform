package com.vantara.platform.iot.domain.services;

import com.vantara.platform.iot.domain.model.valueobjects.*;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AnomalyEpisodeFlowTest {
    private final AnimalId id = new AnimalId("animal");
    private final VitalSignsEvaluator evaluator = new VitalSignsEvaluator();
    private final VitalThresholds thresholds = VitalThresholds.forAgeGroup(AgeGroup.ADULT);
    private List<Deviation> readings(int pulse, double temperature) {
        return evaluator.deviationsOf(new VitalReading(id, new HeartRate(pulse),
                new BodyTemperature(temperature), Instant.EPOCH), thresholds);
    }
    @Test void evaluatesAllFourCriticalDirections() {
        assertEquals(AnomalyType.TEMPERATURE_HIGH, readings(60, 41.2).getFirst().type());
        assertEquals(AnomalyType.TEMPERATURE_LOW, readings(60, 37.0).getFirst().type());
        assertEquals(AnomalyType.HEART_RATE_HIGH, readings(120, 38.5).getFirst().type());
        assertEquals(AnomalyType.HEART_RATE_LOW, readings(30, 38.5).getFirst().type());
        for (var reading : List.of(readings(60, 41.2), readings(60, 37), readings(120, 38.5), readings(30, 38.5)))
            assertEquals(AnomalySeverity.CRITICAL, reading.getFirst().severity());
    }
    @Test void persistentEpisodeOpensOnceThenClosesAndCanReopen() {
        var tracker = new AnomalyEpisodeTracker(3, 3);
        var abnormal = readings(60, 41.2);
        assertTrue(tracker.track(id, abnormal).isEmpty());
        assertTrue(tracker.track(id, abnormal).isEmpty());
        assertEquals(EpisodeTransition.Kind.OPENED, tracker.track(id, abnormal).getFirst().kind());
        assertTrue(tracker.track(id, abnormal).isEmpty());
        assertTrue(tracker.track(id, List.of()).isEmpty());
        assertTrue(tracker.track(id, List.of()).isEmpty());
        assertEquals(EpisodeTransition.Kind.CLOSED, tracker.track(id, List.of()).getFirst().kind());
        tracker.track(id, abnormal); tracker.track(id, abnormal);
        assertEquals(EpisodeTransition.Kind.OPENED, tracker.track(id, abnormal).getFirst().kind());
    }
    @Test void feverSimulationFeedsTheSameEpisodeTracker() {
        var tracker = new AnomalyEpisodeTracker(3, 3);
        var random = new java.util.Random(42);
        var simulator = new SimulatedVitalsProfile();
        for (int i = 0; i < 3; i++) {
            var reading = simulator.sample(id, AgeGroup.ADULT, Instant.EPOCH.plusSeconds(i),
                    SimulationScenario.FEVER, random).orElseThrow();
            var transitions = tracker.track(id, evaluator.deviationsOf(reading, thresholds));
            if (i == 2) assertTrue(transitions.stream().anyMatch(t ->
                    t.kind() == EpisodeTransition.Kind.OPENED && t.deviation().type() == AnomalyType.TEMPERATURE_HIGH
                    && t.deviation().severity() == AnomalySeverity.CRITICAL));
        }
    }
    @Test void warningEscalatesOnlyOnce() {
        var tracker = new AnomalyEpisodeTracker(1, 3);
        assertEquals(EpisodeTransition.Kind.OPENED, tracker.track(id, readings(60, 40.0)).getFirst().kind());
        assertEquals(EpisodeTransition.Kind.ESCALATED, tracker.track(id, readings(60, 41.2)).getFirst().kind());
        assertTrue(tracker.track(id, readings(60, 41.2)).isEmpty());
    }
}
