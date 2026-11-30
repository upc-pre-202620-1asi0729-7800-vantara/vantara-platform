package com.vantara.platform.iot.domain.model.valueobjects;

/**
 * Role with which a user reads IoT data.
 */
public enum ViewerRole {
    /** Sees the animals they own and manages their collars. */
    RANCHER,
    /** Sees the animals linked to their appointments; read only. */
    VETERINARIAN
}
