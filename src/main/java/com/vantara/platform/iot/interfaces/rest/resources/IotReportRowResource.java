package com.vantara.platform.iot.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Report line of one animal. Stats are null when there were no samples in the period.
 */
public record IotReportRowResource(
        String animalId,
        String earTag,
        String name,
        String lotName,
        @Schema(nullable = true) MetricStatsResource heartRate,
        @Schema(nullable = true) MetricStatsResource temperature,
        int sampleCount,
        long anomalies
) {
}
