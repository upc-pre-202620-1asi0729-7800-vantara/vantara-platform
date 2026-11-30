package com.vantara.platform.iot.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * Live reading of a collar.
 *
 * @param heartRate   pulse in bpm
 * @param temperature body temperature in degrees Celsius, one decimal
 * @param recordedAt  instant of the reading (UTC)
 */
@Schema(description = "Live reading of a collar")
public record VitalReadingResource(int heartRate, double temperature, Instant recordedAt) {
}
