package com.vantara.platform.iot.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/**
 * IoT report over a period.
 */
public record IotReportResource(
        @Schema(allowableValues = {"1h", "6h", "24h"}) String period,
        Instant from,
        Instant to,
        List<IotReportRowResource> rows
) {
}
