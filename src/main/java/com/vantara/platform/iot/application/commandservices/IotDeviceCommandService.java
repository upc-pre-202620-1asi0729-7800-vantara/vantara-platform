package com.vantara.platform.iot.application.commandservices;

import com.vantara.platform.iot.domain.model.aggregates.IotDevice;
import com.vantara.platform.iot.domain.model.commands.ActivateDeviceCommand;
import com.vantara.platform.iot.domain.model.commands.DeactivateDeviceCommand;
import com.vantara.platform.iot.domain.model.commands.SimulateScenarioCommand;
import com.vantara.platform.iot.domain.model.valueobjects.SimulationScenario;
import com.vantara.platform.shared.application.result.ApplicationError;
import com.vantara.platform.shared.application.result.Result;

/**
 * Write side of the IoT collars.
 */
public interface IotDeviceCommandService {

    /**
     * @return the active collar; {@code ANIMAL_NOT_FOUND} when the animal does not exist or is not the rancher's
     */
    Result<IotDevice, ApplicationError> handle(ActivateDeviceCommand command);

    /**
     * @return the removed collar; {@code DEVICE_NOT_FOUND} when the animal has no active collar of the rancher
     */
    Result<IotDevice, ApplicationError> handle(DeactivateDeviceCommand command);

    /**
     * @return the forced scenario; {@code SIMULATION_NOT_FOUND} when the simulation is disabled and
     *         {@code DEVICE_NOT_FOUND} when the animal has no active collar of the rancher
     */
    Result<SimulationScenario, ApplicationError> handle(SimulateScenarioCommand command);
}
