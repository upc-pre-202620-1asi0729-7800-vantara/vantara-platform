package com.vantara.platform.iot.domain.services;

import com.vantara.platform.iot.domain.model.aggregates.TelemetrySummary;
import com.vantara.platform.iot.domain.model.valueobjects.IotReportRow;
import com.vantara.platform.iot.domain.model.valueobjects.MetricStats;
import com.vantara.platform.iot.domain.model.valueobjects.MonitoredAnimal;

import java.util.List;

/**
 * Builds the report line of an animal from its interval summaries: averages weighted by sample count, maximum of the
 * maxima and minimum of the minima, plus the number of anomaly episodes.
 */
public class IotReportCalculator {

    /**
     * @param animal         the animal
     * @param summaries      summaries of the animal inside the period, including the open interval if any
     * @param anomalyCount   anomaly episodes of the animal detected inside the period
     */
    public IotReportRow rowFor(MonitoredAnimal animal, List<TelemetrySummary> summaries, long anomalyCount) {
        MetricStats heartRate = null;
        MetricStats temperature = null;
        int samples = 0;
        for (var summary : summaries) {
            if (!summary.getAnimalId().equals(animal.animalId())) {
                continue;
            }
            if (samples == 0) {
                heartRate = summary.getHeartRate();
                temperature = summary.getTemperature();
            } else {
                heartRate = MetricStats.combine(heartRate, samples, summary.getHeartRate(), summary.getSampleCount());
                temperature = MetricStats.combine(temperature, samples, summary.getTemperature(), summary.getSampleCount());
            }
            samples += summary.getSampleCount();
        }
        return new IotReportRow(animal, heartRate, temperature, samples, anomalyCount);
    }
}
