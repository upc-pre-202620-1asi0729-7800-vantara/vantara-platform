package com.vantara.platform.iot.domain.model.queries;

import com.vantara.platform.iot.domain.model.valueobjects.IotViewer;

import java.util.Objects;

/**
 * Live vitals of every animal visible to the viewer, with the herd counters.
 *
 * @param viewer rancher or veterinarian
 */
public record GetMonitoringSnapshotQuery(IotViewer viewer) {
    public GetMonitoringSnapshotQuery {
        Objects.requireNonNull(viewer, "Viewer cannot be null");
    }
}
