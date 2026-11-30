package com.vantara.platform.iot.infrastructure.persistence.jpa.entities;

import com.vantara.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * JPA persistence entity for interval telemetry summaries. One row per animal and interval.
 */
@Entity
@Table(name = "telemetry_summaries",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_telemetry_summaries_animal_interval", columnNames = {"animal_id", "interval_start"}),
        indexes = @Index(name = "idx_telemetry_summaries_interval", columnList = "interval_start"))
@Getter
@Setter
@NoArgsConstructor
public class TelemetrySummaryPersistenceEntity extends AuditableAbstractPersistenceEntity {

    @Column(name = "animal_id", nullable = false, length = 36)
    private String animalId;

    @Column(name = "interval_start", nullable = false)
    private Instant intervalStart;

    @Column(name = "heart_rate_avg", nullable = false)
    private double heartRateAvg;

    @Column(name = "heart_rate_max", nullable = false)
    private double heartRateMax;

    @Column(name = "heart_rate_min", nullable = false)
    private double heartRateMin;

    @Column(name = "temperature_avg", nullable = false)
    private double temperatureAvg;

    @Column(name = "temperature_max", nullable = false)
    private double temperatureMax;

    @Column(name = "temperature_min", nullable = false)
    private double temperatureMin;

    @Column(name = "sample_count", nullable = false)
    private int sampleCount;
}
