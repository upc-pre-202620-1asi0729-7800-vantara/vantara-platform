package com.vantara.platform.iot.domain.model.valueobjects;

/**
 * Identifier of the rancher that owns an animal (the IAM user id, as livestock stores it).
 *
 * @param rancherId the owner key used by livestock
 */
public record RancherId(String rancherId) {
    public RancherId {
        if (rancherId == null || rancherId.isBlank()) {
            throw new IllegalArgumentException("Rancher id cannot be null or blank");
        }
        rancherId = rancherId.trim();
    }
}
