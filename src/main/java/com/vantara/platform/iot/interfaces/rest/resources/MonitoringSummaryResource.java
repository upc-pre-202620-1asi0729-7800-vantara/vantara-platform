package com.vantara.platform.iot.interfaces.rest.resources;

/**
 * Herd counters. {@code monitored} counts the animals with an active collar.
 */
public record MonitoringSummaryResource(int monitored, int normal, int warning, int critical, int noSignal) {
}
