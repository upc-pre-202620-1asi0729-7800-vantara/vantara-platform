package com.vantara.platform.iot.domain.exceptions;

/**
 * Raised when a collar operation does not fit its current state, such as removing a collar that is not active.
 */
public class InvalidDeviceStateException extends RuntimeException {
    public InvalidDeviceStateException(String message) {
        super(message);
    }
}
