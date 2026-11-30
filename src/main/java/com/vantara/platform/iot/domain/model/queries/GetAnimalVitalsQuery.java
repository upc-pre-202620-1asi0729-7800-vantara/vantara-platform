package com.vantara.platform.iot.domain.model.queries;

import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.IotViewer;

import java.util.Objects;

/**
 * Live series, thresholds, status, collar and recent anomalies of one animal visible to the viewer.
 *
 * @param viewer   rancher or veterinarian
 * @param animalId the animal
 */
public record GetAnimalVitalsQuery(IotViewer viewer, AnimalId animalId) {
    public GetAnimalVitalsQuery {
        Objects.requireNonNull(viewer, "Viewer cannot be null");
        Objects.requireNonNull(animalId, "Animal id cannot be null");
    }
}
