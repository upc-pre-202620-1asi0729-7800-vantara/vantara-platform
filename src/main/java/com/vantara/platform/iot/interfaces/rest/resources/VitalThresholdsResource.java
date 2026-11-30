package com.vantara.platform.iot.interfaces.rest.resources;

/**
 * Thresholds applied to an animal (adult or calf bovine).
 */
public record VitalThresholdsResource(VitalRangeResource heartRate, VitalRangeResource temperature) {
}
