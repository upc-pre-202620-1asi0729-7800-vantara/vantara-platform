package com.vantara.platform.iot.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * IoT collar of an animal.
 */
@Schema(description = "IoT collar of an animal")
public record DeviceResource(
        Long id,
        String animalId,
        @Schema(example = "COL-A-001") String serial,
        boolean active,
        @Schema(allowableValues = {"ONLINE", "OFFLINE"}) String status,
        @Schema(minimum = "0", maximum = "100") int battery,
        @Schema(minimum = "0", maximum = "100") int signal,
        Instant lastSeenAt,
        Instant activatedAt
) {
}
