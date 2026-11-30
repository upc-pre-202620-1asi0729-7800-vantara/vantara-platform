package com.vantara.platform.iot.domain.model.valueobjects;

/**
 * Average, maximum and minimum of a vital sign over a set of samples.
 *
 * <p>Invariant: {@code min <= avg <= max}. A floating-point average a hair outside the bounds is clamped.</p>
 */
public record MetricStats(double avg, double max, double min) {
    private static final double TOLERANCE = 1e-6;

    public MetricStats {
        if (!Double.isFinite(avg) || !Double.isFinite(max) || !Double.isFinite(min)) {
            throw new IllegalArgumentException("Metric stats must be finite numbers");
        }
        if (min > max || avg < min - TOLERANCE || avg > max + TOLERANCE) {
            throw new IllegalArgumentException("Metric stats require min <= avg <= max");
        }
        avg = Math.clamp(avg, min, max);
    }

    /**
     * Combines two stats weighted by their sample counts.
     */
    public static MetricStats combine(MetricStats first, int firstCount, MetricStats second, int secondCount) {
        if (firstCount <= 0 || secondCount <= 0) {
            throw new IllegalArgumentException("Sample counts must be positive");
        }
        double avg = (first.avg * firstCount + second.avg * secondCount) / (firstCount + secondCount);
        return new MetricStats(avg, Math.max(first.max, second.max), Math.min(first.min, second.min));
    }
}
