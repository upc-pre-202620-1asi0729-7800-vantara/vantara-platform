package com.vantara.platform.iot.domain.model.valueobjects;

/**
 * Demo scenarios that can be forced on a simulated collar.
 */
public enum SimulationScenario {
    /** Temperature beyond the critical limit, with a higher pulse. */
    FEVER,
    /** Pulse beyond the critical limit. */
    TACHYCARDIA,
    /** The collar stops transmitting. */
    NO_SIGNAL
}
