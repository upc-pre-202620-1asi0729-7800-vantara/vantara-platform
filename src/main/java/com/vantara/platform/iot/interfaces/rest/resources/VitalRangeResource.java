package com.vantara.platform.iot.interfaces.rest.resources;

/**
 * Normal range of a vital sign and its critical limits.
 */
public record VitalRangeResource(double min, double max, double criticalMin, double criticalMax) {
}
