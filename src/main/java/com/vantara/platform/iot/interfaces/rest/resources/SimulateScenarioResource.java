package com.vantara.platform.iot.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Demo scenario to force on a simulated collar.
 */
public record SimulateScenarioResource(
        @NotBlank @Schema(allowableValues = {"FEVER", "TACHYCARDIA", "NO_SIGNAL"}) String scenario
) {
}
