package com.vantara.platform.iot.domain.model.queries;

import com.vantara.platform.iot.domain.model.valueobjects.IotViewer;
import com.vantara.platform.iot.domain.model.valueobjects.ReportPeriod;

import java.util.Objects;

/**
 * IoT report (avg, max, min and anomalies per animal) of the animals visible to the viewer.
 *
 * @param viewer rancher or veterinarian
 * @param period 1h, 6h or 24h
 */
public record GetIotReportQuery(IotViewer viewer, ReportPeriod period) {
    public GetIotReportQuery {
        Objects.requireNonNull(viewer, "Viewer cannot be null");
        Objects.requireNonNull(period, "Period cannot be null");
    }
}
