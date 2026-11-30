package com.vantara.platform.iot.domain.model.valueobjects;

import java.time.Duration;
import java.util.Arrays;

/**
 * Time window of the IoT report.
 */
public enum ReportPeriod {
    LAST_HOUR("1h", Duration.ofHours(1)),
    LAST_6_HOURS("6h", Duration.ofHours(6)),
    LAST_24_HOURS("24h", Duration.ofHours(24));

    private final String code;
    private final Duration duration;

    ReportPeriod(String code, Duration duration) {
        this.code = code;
        this.duration = duration;
    }

    public String code() {
        return code;
    }

    public Duration duration() {
        return duration;
    }

    /**
     * @param code {@code 1h}, {@code 6h} or {@code 24h}
     * @throws IllegalArgumentException for any other value
     */
    public static ReportPeriod fromCode(String code) {
        var wanted = code == null ? "" : code.trim();
        return Arrays.stream(values())
                .filter(period -> period.code.equalsIgnoreCase(wanted))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Report period must be one of 1h, 6h or 24h"));
    }
}
