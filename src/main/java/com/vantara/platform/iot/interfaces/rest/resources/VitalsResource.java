package com.vantara.platform.iot.interfaces.rest.resources;

import java.time.Instant;
import java.util.List;

/**
 * Live monitor: herd counters and the vitals of every visible animal.
 */
public record VitalsResource(MonitoringSummaryResource summary, List<AnimalVitalsResource> animals, Instant generatedAt) {
}
