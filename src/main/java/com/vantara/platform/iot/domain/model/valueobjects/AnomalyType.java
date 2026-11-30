package com.vantara.platform.iot.domain.model.valueobjects;

/**
 * Direction of an out-of-range vital sign.
 */
public enum AnomalyType {
    HEART_RATE_HIGH(VitalSign.HEART_RATE, true),
    HEART_RATE_LOW(VitalSign.HEART_RATE, false),
    TEMPERATURE_HIGH(VitalSign.TEMPERATURE, true),
    TEMPERATURE_LOW(VitalSign.TEMPERATURE, false);

    private final VitalSign vitalSign;
    private final boolean high;

    AnomalyType(VitalSign vitalSign, boolean high) {
        this.vitalSign = vitalSign;
        this.high = high;
    }

    public VitalSign vitalSign() {
        return vitalSign;
    }

    /**
     * @return {@code true} when the value is above the normal range
     */
    public boolean isHigh() {
        return high;
    }

    public static AnomalyType of(VitalSign vitalSign, boolean high) {
        return switch (vitalSign) {
            case HEART_RATE -> high ? HEART_RATE_HIGH : HEART_RATE_LOW;
            case TEMPERATURE -> high ? TEMPERATURE_HIGH : TEMPERATURE_LOW;
        };
    }
}
