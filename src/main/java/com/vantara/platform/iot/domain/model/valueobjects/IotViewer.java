package com.vantara.platform.iot.domain.model.valueobjects;

import java.util.Objects;

/**
 * User that reads IoT data.
 *
 * @param userId IAM user id (for a rancher it is also the livestock owner key)
 * @param role   role used to scope the visible animals
 */
public record IotViewer(String userId, ViewerRole role) {
    public IotViewer {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("Viewer id cannot be null or blank");
        }
        Objects.requireNonNull(role, "Viewer role cannot be null");
    }

    public boolean isRancher() {
        return role == ViewerRole.RANCHER;
    }
}
