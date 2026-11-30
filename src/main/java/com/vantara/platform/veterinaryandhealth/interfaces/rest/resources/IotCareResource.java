
package com.vantara.platform.veterinaryandhealth.interfaces.rest.resources;

import java.time.Instant;

public record IotCareResource(
        Long anomalyId,
        String animalId,
        Long rancherId,
        Instant detectedAt,
        String status,
        String appointmentId
) {
}
