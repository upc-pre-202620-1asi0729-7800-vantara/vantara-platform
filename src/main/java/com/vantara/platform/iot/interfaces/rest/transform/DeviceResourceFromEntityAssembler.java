package com.vantara.platform.iot.interfaces.rest.transform;

import com.vantara.platform.iot.domain.model.aggregates.IotDevice;
import com.vantara.platform.iot.domain.model.valueobjects.DeviceTelemetry;
import com.vantara.platform.iot.interfaces.rest.resources.DeviceResource;

/**
 * Builds {@link DeviceResource} from a collar, optionally overlaid with its live connection data.
 */
public final class DeviceResourceFromEntityAssembler {

    private DeviceResourceFromEntityAssembler() {
    }

    public static DeviceResource toResourceFromEntity(IotDevice device) {
        return toResourceFromEntity(device, null);
    }

    /**
     * @param telemetry live connection data, or {@code null} to use the stored values
     */
    public static DeviceResource toResourceFromEntity(IotDevice device, DeviceTelemetry telemetry) {
        var data = telemetry != null && device.isActive() ? telemetry : device.telemetry();
        return new DeviceResource(
                device.getId(),
                device.getAnimalId().animalId(),
                device.getSerial(),
                device.isActive(),
                data.status().name(),
                data.battery(),
                data.signal(),
                data.lastSeenAt(),
                device.getActivatedAt());
    }
}
