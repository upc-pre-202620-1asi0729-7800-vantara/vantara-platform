package com.vantara.platform.iot.application.internal.commandservices;

import com.vantara.platform.iot.application.commandservices.IotDeviceCommandService;
import com.vantara.platform.iot.application.internal.configuration.IotProperties;
import com.vantara.platform.iot.application.internal.ingestionservices.VitalsIngestionService;
import com.vantara.platform.iot.application.internal.outboundservices.acl.ExternalLivestockService;
import com.vantara.platform.iot.application.internal.outboundservices.simulation.ScenarioRegistry;
import com.vantara.platform.iot.domain.model.aggregates.IotDevice;
import com.vantara.platform.iot.domain.model.commands.ActivateDeviceCommand;
import com.vantara.platform.iot.domain.model.commands.DeactivateDeviceCommand;
import com.vantara.platform.iot.domain.model.commands.SimulateScenarioCommand;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.RancherId;
import com.vantara.platform.iot.domain.model.valueobjects.SimulationScenario;
import com.vantara.platform.iot.domain.repositories.IotDeviceRepository;
import com.vantara.platform.shared.application.result.ApplicationError;
import com.vantara.platform.shared.application.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Optional;

/**
 * Implementation of {@link IotDeviceCommandService}. A collar exists per animal; removing it keeps the record (and its
 * history) and activating it again reuses it.
 */
@Service
public class IotDeviceCommandServiceImpl implements IotDeviceCommandService {

    private static final Logger LOGGER = LoggerFactory.getLogger(IotDeviceCommandServiceImpl.class);

    private final IotDeviceRepository deviceRepository;
    private final ExternalLivestockService livestock;
    private final VitalsIngestionService ingestion;
    private final ScenarioRegistry scenarios;
    private final IotProperties properties;
    private final Clock clock;

    public IotDeviceCommandServiceImpl(
            IotDeviceRepository deviceRepository,
            ExternalLivestockService livestock,
            VitalsIngestionService ingestion,
            ScenarioRegistry scenarios,
            IotProperties properties,
            Clock clock) {
        this.deviceRepository = deviceRepository;
        this.livestock = livestock;
        this.ingestion = ingestion;
        this.scenarios = scenarios;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public Result<IotDevice, ApplicationError> handle(ActivateDeviceCommand command) {
        var animal = livestock.findAnimal(command.animalId())
                .filter(found -> found.rancherId().equals(command.rancherId()));
        if (animal.isEmpty()) {
            return Result.failure(ApplicationError.notFound("animal", command.animalId().animalId()));
        }

        var now = clock.instant();
        var existing = deviceRepository.findByAnimalId(command.animalId());
        if (existing.isPresent()) {
            var device = existing.get();
            if (!device.activate(now)) {
                return Result.success(device);
            }
            var saved = deviceRepository.save(device);
            LOGGER.info("IoT collar reactivated: animal {}", command.animalId().animalId());
            return Result.success(saved);
        }

        var earTag = animal.get().earTag();
        if (earTag == null || earTag.isBlank()) {
            return Result.failure(ApplicationError.businessRuleViolation(
                    "collar-serial", "The animal needs an ear tag to activate a collar"));
        }
        var saved = deviceRepository.save(IotDevice.activateFor(command.animalId(), command.rancherId(), earTag, now));
        LOGGER.info("IoT collar activated: animal {}", command.animalId().animalId());
        return Result.success(saved);
    }

    @Override
    @Transactional
    public Result<IotDevice, ApplicationError> handle(DeactivateDeviceCommand command) {
        var device = activeDeviceOf(command.rancherId(), command.animalId());
        if (device.isEmpty()) {
            return Result.failure(ApplicationError.notFound("device", command.animalId().animalId()));
        }
        return Result.success(deactivate(device.get()));
    }

    @Override
    public Result<SimulationScenario, ApplicationError> handle(SimulateScenarioCommand command) {
        if (!properties.simulation().enabled()) {
            return Result.failure(ApplicationError.notFound("simulation", command.scenario().name()));
        }
        if (activeDeviceOf(command.rancherId(), command.animalId()).isEmpty()) {
            return Result.failure(ApplicationError.notFound("device", command.animalId().animalId()));
        }
        scenarios.trigger(command.animalId(), command.scenario(), properties.simulation().scenarioTicks());
        LOGGER.info("IoT demo scenario {} forced: animal {}", command.scenario(), command.animalId().animalId());
        return Result.success(command.scenario());
    }

    private IotDevice deactivate(IotDevice device) {
        device.deactivate(clock.instant());
        var saved = deviceRepository.save(device);
        scenarios.cancel(device.getAnimalId());
        ingestion.detach(device.getAnimalId());
        LOGGER.info("IoT collar removed: animal {}", device.getAnimalId().animalId());
        return saved;
    }

    private Optional<IotDevice> activeDeviceOf(RancherId rancherId, AnimalId animalId) {
        return deviceRepository.findByAnimalId(animalId)
                .filter(IotDevice::isActive)
                .filter(device -> device.getRancherId().equals(rancherId));
    }
}
