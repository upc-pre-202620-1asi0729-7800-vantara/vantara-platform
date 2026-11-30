package com.vantara.platform.iot.interfaces.rest.transform;

import com.vantara.platform.iot.domain.model.valueobjects.AnimalVitals;
import com.vantara.platform.iot.domain.model.valueobjects.MonitoringSnapshot;
import com.vantara.platform.iot.domain.model.valueobjects.VitalRange;
import com.vantara.platform.iot.domain.model.valueobjects.VitalReading;
import com.vantara.platform.iot.domain.model.valueobjects.VitalThresholds;
import com.vantara.platform.iot.interfaces.rest.resources.AnimalVitalsDetailResource;
import com.vantara.platform.iot.interfaces.rest.resources.AnimalVitalsResource;
import com.vantara.platform.iot.interfaces.rest.resources.MonitoringSummaryResource;
import com.vantara.platform.iot.interfaces.rest.resources.VitalRangeResource;
import com.vantara.platform.iot.interfaces.rest.resources.VitalReadingResource;
import com.vantara.platform.iot.interfaces.rest.resources.VitalThresholdsResource;
import com.vantara.platform.iot.interfaces.rest.resources.VitalsResource;

/**
 * Builds the live monitor resources from the monitoring read models.
 */
public final class VitalsResourceFromEntityAssembler {

    private VitalsResourceFromEntityAssembler() {
    }

    public static VitalsResource toResourceFromEntity(MonitoringSnapshot snapshot) {
        var summary = snapshot.summary();
        return new VitalsResource(
                new MonitoringSummaryResource(summary.monitored(), summary.normal(), summary.warning(),
                        summary.critical(), summary.noSignal()),
                snapshot.animals().stream().map(VitalsResourceFromEntityAssembler::toAnimalResource).toList(),
                snapshot.generatedAt());
    }

    public static AnimalVitalsResource toAnimalResource(AnimalVitals vitals) {
        var animal = vitals.animal();
        return new AnimalVitalsResource(
                animal.animalId().animalId(),
                animal.earTag(),
                animal.name(),
                animal.lotId(),
                animal.lotName(),
                animal.breed(),
                vitals.ageGroup().name(),
                vitals.device() == null ? null
                        : DeviceResourceFromEntityAssembler.toResourceFromEntity(vitals.device(), vitals.telemetry()),
                vitals.latest() == null ? null : toReadingResource(vitals.latest()),
                vitals.status().name(),
                toThresholdsResource(vitals.thresholds()),
                vitals.series().stream().map(reading -> reading.heartRate().beatsPerMinute()).toList(),
                vitals.series().stream().map(reading -> reading.temperature().celsius()).toList());
    }

    public static AnimalVitalsDetailResource toDetailResource(AnimalVitals vitals) {
        var animal = vitals.animal();
        return new AnimalVitalsDetailResource(
                animal.animalId().animalId(),
                animal.earTag(),
                animal.name(),
                animal.lotId(),
                animal.lotName(),
                animal.breed(),
                vitals.ageGroup().name(),
                vitals.device() == null ? null
                        : DeviceResourceFromEntityAssembler.toResourceFromEntity(vitals.device(), vitals.telemetry()),
                vitals.latest() == null ? null : toReadingResource(vitals.latest()),
                vitals.status().name(),
                toThresholdsResource(vitals.thresholds()),
                vitals.series().stream().map(VitalsResourceFromEntityAssembler::toReadingResource).toList(),
                vitals.recentAnomalies().stream().map(AnomalyResourceFromEntityAssembler::toResourceFromEntity).toList());
    }

    private static VitalReadingResource toReadingResource(VitalReading reading) {
        return new VitalReadingResource(
                reading.heartRate().beatsPerMinute(), reading.temperature().celsius(), reading.recordedAt());
    }

    private static VitalThresholdsResource toThresholdsResource(VitalThresholds thresholds) {
        return new VitalThresholdsResource(toRangeResource(thresholds.heartRate()), toRangeResource(thresholds.temperature()));
    }

    private static VitalRangeResource toRangeResource(VitalRange range) {
        return new VitalRangeResource(range.min(), range.max(), range.criticalMin(), range.criticalMax());
    }
}
