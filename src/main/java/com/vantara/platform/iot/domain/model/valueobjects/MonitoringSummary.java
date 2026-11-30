package com.vantara.platform.iot.domain.model.valueobjects;

import java.util.Collection;

/**
 * Counters of the herd summary. Animals without a collar are not monitored and are not counted.
 */
public record MonitoringSummary(int monitored, int normal, int warning, int critical, int noSignal) {

    public static MonitoringSummary of(Collection<VitalStatus> statuses) {
        int normal = 0;
        int warning = 0;
        int critical = 0;
        int noSignal = 0;
        for (var status : statuses) {
            switch (status) {
                case NORMAL -> normal++;
                case WARNING -> warning++;
                case CRITICAL -> critical++;
                case NO_SIGNAL -> noSignal++;
                case NO_DEVICE -> { }
            }
        }
        return new MonitoringSummary(normal + warning + critical + noSignal, normal, warning, critical, noSignal);
    }
}
