package com.vantara.platform.iot.infrastructure.scheduling;

import com.vantara.platform.iot.application.internal.ingestionservices.VitalsIngestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Daily retention job: deletes the summaries older than {@code iot.retention-days}. Runs at 03:15 UTC.
 */
@Component
public class RetentionScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(RetentionScheduler.class);

    private final VitalsIngestionService ingestion;

    public RetentionScheduler(VitalsIngestionService ingestion) {
        this.ingestion = ingestion;
    }

    @Scheduled(cron = "0 15 3 * * *", zone = "UTC")
    public void purgeExpiredSummaries() {
        try {
            ingestion.purgeExpiredSummaries();
        } catch (RuntimeException exception) {
            LOGGER.error("Could not purge expired IoT summaries", exception);
        }
    }
}
