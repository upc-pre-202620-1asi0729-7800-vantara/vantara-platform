package com.vantara.platform.iot.interfaces.rest.resources;

/**
 * Average, maximum and minimum of a vital sign over the report period.
 */
public record MetricStatsResource(double avg, double max, double min) {
}
