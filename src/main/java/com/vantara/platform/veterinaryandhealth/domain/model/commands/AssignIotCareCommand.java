
package com.vantara.platform.veterinaryandhealth.domain.model.commands;

/**
 * Command to assign a veterinarian to a pending IoT care.
 *
 * @param anomalyId IoT anomaly identifier
 * @param rancherId authenticated rancher identifier
 * @param veterinarianId veterinarian selected by the rancher
 */
public record AssignIotCareCommand(
        Long anomalyId,
        Long rancherId,
        Long veterinarianId
) {
    public AssignIotCareCommand {
        if (anomalyId == null || anomalyId <= 0) {
            throw new IllegalArgumentException("Anomaly id must be valid");
        }
        if (rancherId == null || rancherId <= 0) {
            throw new IllegalArgumentException("Rancher id must be valid");
        }
        if (veterinarianId == null || veterinarianId <= 0) {
            throw new IllegalArgumentException("Veterinarian id must be valid");
        }
        if (rancherId.equals(veterinarianId)) {
            throw new IllegalArgumentException(
                    "Rancher cannot assign themselves as veterinarian");
        }
    }
}
