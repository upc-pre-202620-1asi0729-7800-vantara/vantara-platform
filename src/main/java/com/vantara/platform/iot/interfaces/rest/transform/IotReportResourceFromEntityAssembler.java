package com.vantara.platform.iot.interfaces.rest.transform;

import com.vantara.platform.iot.domain.model.valueobjects.IotReport;
import com.vantara.platform.iot.domain.model.valueobjects.IotReportRow;
import com.vantara.platform.iot.domain.model.valueobjects.MetricStats;
import com.vantara.platform.iot.interfaces.rest.resources.IotReportResource;
import com.vantara.platform.iot.interfaces.rest.resources.IotReportRowResource;
import com.vantara.platform.iot.interfaces.rest.resources.MetricStatsResource;

/**
 * Builds {@link IotReportResource} from the IoT report. Pulse stats are rounded to one decimal and temperature stats
 * to two.
 */
public final class IotReportResourceFromEntityAssembler {

    private IotReportResourceFromEntityAssembler() {
    }

    public static IotReportResource toResourceFromEntity(IotReport report) {
        return new IotReportResource(
                report.period().code(),
                report.from(),
                report.to(),
                report.rows().stream().map(IotReportResourceFromEntityAssembler::toRowResource).toList());
    }

    private static IotReportRowResource toRowResource(IotReportRow row) {
        var animal = row.animal();
        return new IotReportRowResource(
                animal.animalId().animalId(),
                animal.earTag(),
                animal.name(),
                animal.lotName(),
                toStatsResource(row.heartRate(), 1),
                toStatsResource(row.temperature(), 2),
                row.sampleCount(),
                row.anomalies());
    }

    private static MetricStatsResource toStatsResource(MetricStats stats, int decimals) {
        if (stats == null) {
            return null;
        }
        return new MetricStatsResource(round(stats.avg(), decimals), round(stats.max(), decimals), round(stats.min(), decimals));
    }

    private static double round(double value, int decimals) {
        double factor = Math.pow(10, decimals);
        return Math.round(value * factor) / factor;
    }
}
