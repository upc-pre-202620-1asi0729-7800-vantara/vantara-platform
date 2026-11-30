package com.vantara.platform.iot.interfaces.rest;

import com.vantara.platform.shared.application.result.ApplicationError;
import com.vantara.platform.shared.interfaces.rest.resources.ErrorResource;
import com.vantara.platform.shared.interfaces.rest.transform.ErrorResponseAssembler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Error responses shared by the IoT controllers, always in the {@link ErrorResource} schema.
 */
final class IotErrorResponses {

    private IotErrorResponses() {
    }

    static ResponseEntity<ErrorResource> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorResource("UNAUTHORIZED", "Authentication is required"));
    }

    static ResponseEntity<ErrorResource> forbidden() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResource("FORBIDDEN", "IoT monitoring is not available for this account"));
    }

    static ResponseEntity<ErrorResource> animalNotFound(String animalId) {
        return ErrorResponseAssembler.toErrorResponseFromApplicationError(ApplicationError.notFound("animal", animalId));
    }

    static ResponseEntity<ErrorResource> invalidParameter(String name) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResource("VALIDATION_ERROR", "Parameter '" + name + "' is invalid"));
    }
}
