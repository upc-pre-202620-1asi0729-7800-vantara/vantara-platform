package com.vantara.platform.iot.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Detail of one animal: live readings (oldest first) and anomaly episodes of the last 24 h (newest first).
 */
@Schema(description = "Live detail of one animal")
public record AnimalVitalsDetailResource(
        String animalId,
        String earTag,
        String name,
        String lotId,
        String lotName,
        String breed,
        String ageGroup,
        @Schema(nullable = true) DeviceResource device,
        @Schema(nullable = true) VitalReadingResource latest,
        String status,
        VitalThresholdsResource thresholds,
        List<VitalReadingResource> readings,
        List<AnomalyResource> recentAnomalies
) {
}
