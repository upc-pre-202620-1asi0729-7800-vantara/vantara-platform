package com.vantara.platform.iot.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Live vitals of one animal on the monitor. Series are oldest first.
 */
@Schema(description = "Live vitals of one animal")
public record AnimalVitalsResource(
        String animalId,
        String earTag,
        String name,
        String lotId,
        String lotName,
        String breed,
        @Schema(allowableValues = {"ADULT", "CALF"}) String ageGroup,
        @Schema(nullable = true) DeviceResource device,
        @Schema(nullable = true) VitalReadingResource latest,
        @Schema(allowableValues = {"NORMAL", "WARNING", "CRITICAL", "NO_SIGNAL", "NO_DEVICE"}) String status,
        VitalThresholdsResource thresholds,
        List<Integer> heartRateSeries,
        List<Double> temperatureSeries
) {
}
