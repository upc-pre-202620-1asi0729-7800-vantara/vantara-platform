package com.vantara.platform.iot.domain.services;

import com.vantara.platform.iot.domain.model.valueobjects.AnomalySeverity;
import com.vantara.platform.iot.domain.model.valueobjects.AnomalyType;
import com.vantara.platform.iot.domain.model.valueobjects.Deviation;
import com.vantara.platform.iot.domain.model.valueobjects.VitalReading;
import com.vantara.platform.iot.domain.model.valueobjects.VitalSign;
import com.vantara.platform.iot.domain.model.valueobjects.VitalStatus;
import com.vantara.platform.iot.domain.model.valueobjects.VitalThresholds;

import java.util.ArrayList;
import java.util.List;

/**
 * Compares a reading against the thresholds of the animal. Pulse and temperature are checked independently.
 */
public class VitalSignsEvaluator {

    /**
     * @return every out-of-range vital sign of the reading; empty when the reading is normal
     */
    public List<Deviation> deviationsOf(VitalReading reading, VitalThresholds thresholds) {
        var deviations = new ArrayList<Deviation>(2);
        for (var vitalSign : VitalSign.values()) {
            double value = reading.valueOf(vitalSign);
            var range = thresholds.rangeOf(vitalSign);
            range.severityOf(value).ifPresent(severity ->
                    deviations.add(new Deviation(AnomalyType.of(vitalSign, value > range.max()), severity, value)));
        }
        return List.copyOf(deviations);
    }

    /**
     * @return {@code CRITICAL} when any deviation is critical, {@code WARNING} when any exists, else {@code NORMAL}
     */
    public VitalStatus statusOf(List<Deviation> deviations) {
        if (deviations.stream().anyMatch(deviation -> deviation.severity() == AnomalySeverity.CRITICAL)) {
            return VitalStatus.CRITICAL;
        }
        return deviations.isEmpty() ? VitalStatus.NORMAL : VitalStatus.WARNING;
    }
}
