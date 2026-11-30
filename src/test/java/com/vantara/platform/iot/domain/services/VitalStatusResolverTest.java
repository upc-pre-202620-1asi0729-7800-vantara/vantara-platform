package com.vantara.platform.iot.domain.services;

import com.vantara.platform.iot.domain.model.aggregates.IotDevice;
import com.vantara.platform.iot.domain.model.valueobjects.*;
import org.junit.jupiter.api.Test;
import java.time.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class VitalStatusResolverTest {
    @Test void zeroLiveSignalOverridesRecentReadingWithoutCreatingAnAnomaly() {
        var now = Instant.parse("2026-01-01T00:00:00Z");
        var id = new AnimalId("animal-1");
        var device = IotDevice.activateFor(id, new RancherId("1"), "A1", now);
        var reading = new VitalReading(id, new HeartRate(65), new BodyTemperature(38.5), now);
        var resolver = new VitalStatusResolver(new VitalSignsEvaluator(), Duration.ofSeconds(120));
        assertEquals(VitalStatus.NO_SIGNAL, resolver.resolve(device,
                new DeviceTelemetry(DeviceStatus.ONLINE, 100, 0, now), reading,
                VitalThresholds.forAgeGroup(AgeGroup.ADULT), now));
        assertEquals(VitalStatus.NORMAL, resolver.resolve(device,
                new DeviceTelemetry(DeviceStatus.ONLINE, 100, 50, now), reading,
                VitalThresholds.forAgeGroup(AgeGroup.ADULT), now));
    }
}
