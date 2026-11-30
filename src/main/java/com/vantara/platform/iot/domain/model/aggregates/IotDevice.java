package com.vantara.platform.iot.domain.model.aggregates;

import com.vantara.platform.iot.domain.exceptions.InvalidDeviceStateException;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.DeviceStatus;
import com.vantara.platform.iot.domain.model.valueobjects.DeviceTelemetry;
import com.vantara.platform.iot.domain.model.valueobjects.RancherId;
import com.vantara.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;

import java.time.Instant;
import java.util.Objects;

/**
 * Virtual IoT collar of one animal. An animal has at most one collar: removing it deactivates the record and
 * activating it again reuses the same record.
 *
 * <p>Lifecycle: {@code active <-> inactive}. While inactive the collar is reported as {@link DeviceStatus#OFFLINE}
 * and is not simulated.</p>
 */
public class IotDevice extends AbstractDomainAggregateRoot<IotDevice> {

    private static final String SERIAL_PREFIX = "COL-";
    private static final int FULL = 100;

    private Long id;
    private AnimalId animalId;
    private RancherId rancherId;
    private String serial;
    private boolean active;
    private DeviceStatus status;
    private int battery;
    private int signal;
    private Instant lastSeenAt;
    private Instant activatedAt;
    private Instant deactivatedAt;

    private IotDevice() {
    }

    /**
     * Activates a new virtual collar for an animal. The serial is derived from the ear tag ({@code COL-<ear tag>}).
     *
     * @param animalId  animal that wears the collar
     * @param rancherId owner of the animal, copied from livestock
     * @param earTag    ear tag of the animal
     * @param now       activation instant
     * @return an active, online collar with full battery and signal
     */
    public static IotDevice activateFor(AnimalId animalId, RancherId rancherId, String earTag, Instant now) {
        Objects.requireNonNull(animalId, "Animal id cannot be null");
        Objects.requireNonNull(rancherId, "Rancher id cannot be null");
        Objects.requireNonNull(now, "Activation instant cannot be null");
        if (earTag == null || earTag.isBlank()) {
            throw new IllegalArgumentException("The ear tag is required to name the collar");
        }

        var device = new IotDevice();
        device.animalId = animalId;
        device.rancherId = rancherId;
        device.serial = SERIAL_PREFIX + earTag.trim().toUpperCase();
        device.active = true;
        device.status = DeviceStatus.ONLINE;
        device.battery = FULL;
        device.signal = FULL;
        device.activatedAt = now;
        return device;
    }

    /**
     * Rebuilds a collar from its persisted state.
     */
    public static IotDevice reconstitute(
            Long id,
            AnimalId animalId,
            RancherId rancherId,
            String serial,
            boolean active,
            DeviceStatus status,
            int battery,
            int signal,
            Instant lastSeenAt,
            Instant activatedAt,
            Instant deactivatedAt
    ) {
        if (id == null || id <= 0L) {
            throw new IllegalArgumentException("Invalid device id");
        }
        var device = new IotDevice();
        device.id = id;
        device.animalId = Objects.requireNonNull(animalId, "Animal id cannot be null");
        device.rancherId = Objects.requireNonNull(rancherId, "Rancher id cannot be null");
        device.serial = Objects.requireNonNull(serial, "Serial cannot be null");
        device.active = active;
        device.status = Objects.requireNonNull(status, "Status cannot be null");
        device.battery = battery;
        device.signal = signal;
        device.lastSeenAt = lastSeenAt;
        device.activatedAt = Objects.requireNonNull(activatedAt, "Activation instant cannot be null");
        device.deactivatedAt = deactivatedAt;
        return device;
    }

    /**
     * Activates again a collar that was removed. Does nothing when it is already active.
     *
     * @param now activation instant
     * @return {@code true} when the collar changed from inactive to active
     */
    public boolean activate(Instant now) {
        Objects.requireNonNull(now, "Activation instant cannot be null");
        if (active) {
            return false;
        }
        this.active = true;
        this.status = DeviceStatus.ONLINE;
        this.signal = FULL;
        this.activatedAt = now;
        this.deactivatedAt = null;
        return true;
    }

    /**
     * Removes the collar from the animal: it stops being simulated and monitored.
     *
     * @param now deactivation instant
     * @throws InvalidDeviceStateException when the collar is not active
     */
    public void deactivate(Instant now) {
        Objects.requireNonNull(now, "Deactivation instant cannot be null");
        if (!active) {
            throw new InvalidDeviceStateException("The collar of this animal is not active");
        }
        this.active = false;
        this.status = DeviceStatus.OFFLINE;
        this.signal = 0;
        this.deactivatedAt = now;
    }

    /**
     * Applies the latest connection data of the collar. Ignored while the collar is inactive.
     *
     * @param telemetry status, battery, signal and last contact
     */
    public void refreshStatus(DeviceTelemetry telemetry) {
        Objects.requireNonNull(telemetry, "Telemetry cannot be null");
        if (!active) {
            return;
        }
        this.status = telemetry.status();
        this.battery = telemetry.battery();
        this.signal = telemetry.signal();
        if (telemetry.lastSeenAt() != null) {
            this.lastSeenAt = telemetry.lastSeenAt();
        }
    }

    /**
     * @return the connection data as last stored
     */
    public DeviceTelemetry telemetry() {
        return new DeviceTelemetry(getStatus(), battery, signal, lastSeenAt);
    }

    public Long getId() {
        return id;
    }

    public AnimalId getAnimalId() {
        return animalId;
    }

    public RancherId getRancherId() {
        return rancherId;
    }

    public String getSerial() {
        return serial;
    }

    public boolean isActive() {
        return active;
    }

    /**
     * @return {@link DeviceStatus#OFFLINE} while inactive; otherwise the last reported status
     */
    public DeviceStatus getStatus() {
        return active ? status : DeviceStatus.OFFLINE;
    }

    public int getBattery() {
        return battery;
    }

    public int getSignal() {
        return signal;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    public Instant getActivatedAt() {
        return activatedAt;
    }

    public Instant getDeactivatedAt() {
        return deactivatedAt;
    }
}
