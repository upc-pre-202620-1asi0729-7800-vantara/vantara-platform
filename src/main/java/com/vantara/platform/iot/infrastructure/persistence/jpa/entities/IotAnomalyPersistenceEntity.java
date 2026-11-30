package com.vantara.platform.iot.infrastructure.persistence.jpa.entities;

import com.vantara.platform.iot.domain.model.valueobjects.AnomalySeverity;
import com.vantara.platform.iot.domain.model.valueobjects.AnomalyType;
import com.vantara.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * JPA persistence entity for anomaly episodes.
 */
@Entity
@Table(name = "iot_anomalies",
        indexes = {
                @Index(name = "idx_iot_anomalies_animal_detected", columnList = "animal_id, detected_at"),
                @Index(name = "idx_iot_anomalies_resolved", columnList = "resolved_at")
        })
@Getter
@Setter
@NoArgsConstructor
public class IotAnomalyPersistenceEntity extends AuditableAbstractPersistenceEntity {

    @Column(name = "animal_id", nullable = false, length = 36)
    private String animalId;

    @Column(name = "rancher_id", nullable = false, length = 64)
    private String rancherId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AnomalyType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AnomalySeverity severity;

    @Column(name = "peak_value", nullable = false)
    private double peakValue;

    @Column(name = "detected_at", nullable = false)
    private Instant detectedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;
}
