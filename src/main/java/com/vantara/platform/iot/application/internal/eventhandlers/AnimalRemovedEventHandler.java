package com.vantara.platform.iot.application.internal.eventhandlers;

import com.vantara.platform.iot.application.commandservices.IotDeviceCommandService;
import com.vantara.platform.iot.domain.model.aggregates.IotDevice;
import com.vantara.platform.iot.domain.model.commands.DeactivateDeviceCommand;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.repositories.IotDeviceRepository;
import com.vantara.platform.livestockmanagement.interfaces.events.AnimalRemovedIntegrationEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Removes the collar of an animal deleted from the livestock inventory.
 *
 * <p>It runs after the livestock transaction commits, in its own transaction: a failure here never rolls back the
 * removal of the animal, and a removal that rolls back never touches the collar.</p>
 */
@Service("iotAnimalRemovedEventHandler")
public class AnimalRemovedEventHandler {

    private final IotDeviceRepository deviceRepository;
    private final IotDeviceCommandService commandService;

    public AnimalRemovedEventHandler(IotDeviceRepository deviceRepository, IotDeviceCommandService commandService) {
        this.deviceRepository = deviceRepository;
        this.commandService = commandService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(AnimalRemovedIntegrationEvent event) {
        if (event.animalId() == null || event.animalId().isBlank()) {
            return;
        }
        deviceRepository.findByAnimalId(new AnimalId(event.animalId()))
                .filter(IotDevice::isActive)
                .ifPresent(device -> commandService.handle(
                        new DeactivateDeviceCommand(device.getRancherId(), device.getAnimalId())));
    }
}
