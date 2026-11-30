package com.vantara.platform.iot.interfaces.rest.transform;

import com.vantara.platform.iot.domain.model.aggregates.IotAnomaly;
import com.vantara.platform.iot.interfaces.rest.resources.AnomalyResource;

/**
 * Builds {@link AnomalyResource} from an anomaly episode.
 */
public final class AnomalyResourceFromEntityAssembler {

    private AnomalyResourceFromEntityAssembler() {
    }

    public static AnomalyResource toResourceFromEntity(IotAnomaly anomaly) {
        return new AnomalyResource(
                anomaly.getId(),
                anomaly.getAnimalId().animalId(),
                anomaly.getType().name(),
                anomaly.getSeverity().name(),
                anomaly.getPeakValue(),
                anomaly.getDetectedAt(),
                anomaly.getResolvedAt());
    }
}
