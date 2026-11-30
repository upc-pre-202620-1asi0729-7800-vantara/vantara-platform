package com.vantara.platform.iot.domain.services;

import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.AnomalySeverity;
import com.vantara.platform.iot.domain.model.valueobjects.Deviation;
import com.vantara.platform.iot.domain.model.valueobjects.EpisodeTransition;
import com.vantara.platform.iot.domain.model.valueobjects.EpisodeTransition.Kind;
import com.vantara.platform.iot.domain.model.valueobjects.VitalSign;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns the stream of readings of each animal into anomaly episodes, one per vital sign at a time.
 *
 * <p>An episode opens after {@code confirmReadings} consecutive out-of-range readings and closes after
 * {@code clearReadings} consecutive in-range readings. While it is open it can escalate from warning to critical.
 * This keeps one anomaly per episode instead of one per reading.</p>
 *
 * <p>The tracker keeps its counters in memory and is not thread-safe: the caller serializes the calls.</p>
 */
public class AnomalyEpisodeTracker {

    private final int confirmReadings;
    private final int clearReadings;
    private final Map<Key, State> states = new HashMap<>();

    /**
     * @param confirmReadings consecutive out-of-range readings that open an episode, at least 1
     * @param clearReadings   consecutive in-range readings that close it, at least 1
     */
    public AnomalyEpisodeTracker(int confirmReadings, int clearReadings) {
        if (confirmReadings < 1 || clearReadings < 1) {
            throw new IllegalArgumentException("Confirm and clear readings must be at least 1");
        }
        this.confirmReadings = confirmReadings;
        this.clearReadings = clearReadings;
    }

    /**
     * Applies the deviations of one reading of an animal.
     *
     * @param animalId   animal of the reading
     * @param deviations out-of-range vital signs of the reading (at most one per vital sign)
     * @return the transitions produced, possibly empty
     */
    public List<EpisodeTransition> track(AnimalId animalId, List<Deviation> deviations) {
        var transitions = new ArrayList<EpisodeTransition>(2);
        for (var vitalSign : VitalSign.values()) {
            var deviation = deviations.stream().filter(d -> d.vitalSign() == vitalSign).findFirst().orElse(null);
            var key = new Key(animalId, vitalSign);
            var state = states.get(key);

            if (deviation != null) {
                if (state == null) {
                    state = new State();
                    states.put(key, state);
                }
                onOutOfRange(animalId, state, deviation, transitions);
            } else if (state != null) {
                if (onInRange(animalId, state, transitions)) {
                    states.remove(key);
                }
            }
        }
        return List.copyOf(transitions);
    }

    /**
     * Restores an episode that is still open in storage, for example after a restart.
     */
    public void restoreOpen(AnimalId animalId, Deviation episode) {
        var state = new State();
        state.episode = episode;
        states.put(new Key(animalId, episode.vitalSign()), state);
    }

    /**
     * @return {@code true} when the animal has an open episode for the vital sign
     */
    public boolean isOpen(AnimalId animalId, VitalSign vitalSign) {
        var state = states.get(new Key(animalId, vitalSign));
        return state != null && state.episode != null;
    }

    /**
     * Discards everything tracked for an animal, for example when its collar is removed.
     */
    public void forget(AnimalId animalId) {
        states.keySet().removeIf(key -> key.animalId.equals(animalId));
    }

    private void onOutOfRange(AnimalId animalId, State state, Deviation deviation, List<EpisodeTransition> out) {
        if (state.episode == null) {
            state.outOfRange++;
            state.pending = Deviation.worst(state.pending, deviation);
            if (state.outOfRange >= confirmReadings) {
                state.episode = state.pending;
                state.pending = null;
                state.outOfRange = 0;
                state.inRange = 0;
                out.add(new EpisodeTransition(Kind.OPENED, animalId, state.episode));
            }
            return;
        }

        state.inRange = 0;
        var episode = state.episode;
        boolean escalates = deviation.severity() == AnomalySeverity.CRITICAL
                && episode.severity() == AnomalySeverity.WARNING;
        double peak = deviation.type() == episode.type() && deviation.isMoreExtremeThan(episode)
                ? deviation.value()
                : episode.value();
        state.episode = new Deviation(episode.type(), escalates ? AnomalySeverity.CRITICAL : episode.severity(), peak);
        if (escalates) {
            out.add(new EpisodeTransition(Kind.ESCALATED, animalId, deviation));
        }
    }

    /**
     * @return {@code true} when the state can be dropped
     */
    private boolean onInRange(AnimalId animalId, State state, List<EpisodeTransition> out) {
        if (state.episode == null) {
            return true;
        }
        state.inRange++;
        if (state.inRange >= clearReadings) {
            out.add(new EpisodeTransition(Kind.CLOSED, animalId, state.episode));
            return true;
        }
        return false;
    }

    private record Key(AnimalId animalId, VitalSign vitalSign) {
    }

    private static final class State {
        private int outOfRange;
        private int inRange;
        private Deviation pending;
        private Deviation episode;
    }
}
