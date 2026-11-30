package com.vantara.platform.veterinaryandhealth.infrastructure.persistence.jpa.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;

/** Durable, unique care decision for a physiological anomaly episode. */
@Entity
@Table(name = "iot_care")
@Getter @Setter @NoArgsConstructor
public class IotCarePersistenceEntity {
    @Id
    @Column(name = "anomaly_id")
    private Long anomalyId;
    @Column(name = "animal_id", nullable = false, length = 36)
    private String animalId;
    @Column(name = "rancher_id", nullable = false)
    private Long rancherId;
    @Column(nullable = false, length = 32)
    private String status;
    @Column(name = "appointment_id", unique = true, length = 36)
    private String appointmentId;
    @Column(name = "detected_at", nullable = false)
    private Instant detectedAt;
}
