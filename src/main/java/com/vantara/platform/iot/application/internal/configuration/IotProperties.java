package com.vantara.platform.iot.application.internal.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * IoT settings bound from {@code iot.*}. Every value can be overridden by environment variables
 * (for example {@code IOT_SIMULATION_ENABLED}, {@code IOT_RETENTION_DAYS}); nothing here is secret.
 *
 * @param simulation    simulated collars
 * @param summary       persisted interval summaries
 * @param retentionDays days a summary is kept before the daily purge deletes it
 * @param anomaly       anomaly episode rules
 * @param status        status resolution
 * @param live          in-memory live buffer
 */
@ConfigurationProperties(prefix = "iot")
public record IotProperties(
        @DefaultValue Simulation simulation,
        @DefaultValue Summary summary,
        @DefaultValue("7") int retentionDays,
        @DefaultValue Anomaly anomaly,
        @DefaultValue Status status,
        @DefaultValue Live live
) {
    public IotProperties {
        if (retentionDays < 1) {
            throw new IllegalArgumentException("iot.retention-days must be at least 1");
        }
    }

    /**
     * @param enabled       generate readings for the active collars (off by default, on only in one instance)
     * @param tickSeconds   seconds between two readings of a collar
     * @param scenarioTicks readings a forced demo scenario lasts
     */
    public record Simulation(
            @DefaultValue("false") boolean enabled,
            @DefaultValue("5") int tickSeconds,
            @DefaultValue("24") int scenarioTicks
    ) {
        public Simulation {
            if (tickSeconds < 1 || scenarioTicks < 1) {
                throw new IllegalArgumentException("iot.simulation tick-seconds and scenario-ticks must be positive");
            }
        }
    }

    /**
     * @param intervalMinutes length of a persisted summary interval
     */
    public record Summary(@DefaultValue("5") int intervalMinutes) {
        public Summary {
            if (intervalMinutes < 1) {
                throw new IllegalArgumentException("iot.summary.interval-minutes must be positive");
            }
        }

        public Duration interval() {
            return Duration.ofMinutes(intervalMinutes);
        }
    }

    /**
     * @param confirmReadings consecutive out-of-range readings that open an episode
     * @param clearReadings   consecutive in-range readings that resolve it
     */
    public record Anomaly(@DefaultValue("3") int confirmReadings, @DefaultValue("3") int clearReadings) {
    }

    /**
     * @param staleSeconds age after which the latest reading counts as "no signal"
     */
    public record Status(@DefaultValue("120") int staleSeconds) {
        public Duration staleAfter() {
            return Duration.ofSeconds(staleSeconds);
        }
    }

    /**
     * @param bufferSize live readings kept per animal for the series
     */
    public record Live(@DefaultValue("60") int bufferSize) {
        public Live {
            if (bufferSize < 1) {
                throw new IllegalArgumentException("iot.live.buffer-size must be positive");
            }
        }
    }
}
