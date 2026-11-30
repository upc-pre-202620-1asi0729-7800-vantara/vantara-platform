package com.vantara.platform.iot.domain.model.queries;

import com.vantara.platform.iot.domain.model.valueobjects.RancherId;

import java.util.Objects;

/**
 * Collars of the animals of a rancher, active and removed.
 *
 * @param rancherId the rancher
 */
public record GetDevicesQuery(RancherId rancherId) {
    public GetDevicesQuery {
        Objects.requireNonNull(rancherId, "Rancher id cannot be null");
    }
}
