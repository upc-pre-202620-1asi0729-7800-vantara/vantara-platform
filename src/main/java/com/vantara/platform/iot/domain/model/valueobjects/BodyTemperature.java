package com.vantara.platform.iot.domain.model.valueobjects;

/**
 * Body temperature of an animal in degrees Celsius, kept with one decimal.
 *
 * @param celsius temperature between 25 and 45 degrees; rounded to one decimal
 */
public record BodyTemperature(double celsius) {
    public static final double MIN = 25.0;
    public static final double MAX = 45.0;

    public BodyTemperature {
        if (!Double.isFinite(celsius) || celsius < MIN || celsius > MAX) {
            throw new IllegalArgumentException("Body temperature must be between 25 and 45 degrees Celsius");
        }
        celsius = Math.round(celsius * 10.0) / 10.0;
    }
}
