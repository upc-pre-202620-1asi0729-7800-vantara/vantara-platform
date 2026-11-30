package com.vantara.platform.iot.infrastructure.scheduling;

import com.vantara.platform.iot.application.internal.ingestionservices.VitalsIngestionService;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Persists the summary intervals once they end (checked every minute, so a summary lands at most one minute after its
 * interval closes) and flushes the open ones on an orderly shutdown.
 *
 * <p>The stop grace period of the host ({@code docker stop}, {@code TimeoutStopSec}) should be at least 30 s.</p>
 */
@Component
public class SummaryFlushScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(SummaryFlushScheduler.class);

    private final VitalsIngestionService ingestion;

    public SummaryFlushScheduler(VitalsIngestionService ingestion) {
        this.ingestion = ingestion;
    }

    @Scheduled(fixedDelay = 60, initialDelay = 60, timeUnit = TimeUnit.SECONDS)
    public void flushEndedIntervals() {
        try {
            ingestion.flushEndedIntervals();
        } catch (RuntimeException exception) {
            LOGGER.error("Could not persist the ended IoT summary intervals", exception);
        }
    }

    @PreDestroy
    public void flushOnShutdown() {
        try {
            ingestion.flushAll();
        } catch (RuntimeException exception) {
            LOGGER.error("Could not flush the open IoT summary intervals on shutdown", exception);
        }
    }
}
