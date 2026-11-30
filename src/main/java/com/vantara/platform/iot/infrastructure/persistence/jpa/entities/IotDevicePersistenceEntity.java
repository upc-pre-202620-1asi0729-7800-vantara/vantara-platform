package com.vantara.platform.iot.infrastructure.persistence.jpa.entities;

import com.vantara.platform.iot.domain.model.valueobjects.DeviceStatus;
import com.vantara.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * JPA persistence entity for virtual IoT collars. One row per animal.
 */
@Entity
@Table(name = "iot_devices",
        uniqueConstraints = @UniqueConstraint(name = "uk_iot_devices_animal", columnNames = "animal_id"),
        indexes = @Index(name = "idx_iot_devices_rancher", columnList = "rancher_id"))
@Getter
@Setter
@NoArgsConstructor
public class IotDevicePersistenceEntity extends AuditableAbstractPersistenceEntity {

    @Column(name = "animal_id", nullable = false, length = 36)
    private String animalId;

    @Column(name = "rancher_id", nullable = false, length = 64)
    private String rancherId;

    @Column(name = "serial_number", nullable = false, length = 80)
    private String serial;

    @Column(nullable = false)
    private boolean active;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private DeviceStatus status;

    @Column(nullable = false)
    private int battery;

    // "signal" is a reserved word in MySQL
    @Column(name = "signal_strength", nullable = false)
    private int signal;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    @Column(name = "activated_at", nullable = false)
    private Instant activatedAt;

    @Column(name = "deactivated_at")
    private Instant deactivatedAt;
}
