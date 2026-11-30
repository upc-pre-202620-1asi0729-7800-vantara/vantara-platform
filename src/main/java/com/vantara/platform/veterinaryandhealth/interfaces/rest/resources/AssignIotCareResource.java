
package com.vantara.platform.veterinaryandhealth.interfaces.rest.resources;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AssignIotCareResource(
        @NotNull
        @Positive
        Long veterinarianId
) {
}
