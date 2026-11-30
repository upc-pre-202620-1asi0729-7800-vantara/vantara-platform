package com.vantara.platform.iot.domain.model.valueobjects;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * IoT report of the animals visible to a viewer over a period.
 *
 * @param period selected period
 * @param from   start of the window (inclusive)
 * @param to     end of the window
 * @param rows   one row per animal
 */
public record IotReport(ReportPeriod period, Instant from, Instant to, List<IotReportRow> rows) {
    public IotReport {
        Objects.requireNonNull(period, "Period cannot be null");
        Objects.requireNonNull(from, "Start cannot be null");
        Objects.requireNonNull(to, "End cannot be null");
        rows = List.copyOf(rows);
    }
}
