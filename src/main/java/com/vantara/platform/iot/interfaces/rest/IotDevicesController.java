package com.vantara.platform.iot.interfaces.rest;

import com.vantara.platform.iot.application.access.IotAccessPolicy;
import com.vantara.platform.iot.application.commandservices.IotDeviceCommandService;
import com.vantara.platform.iot.application.queryservices.IotQueryService;
import com.vantara.platform.iot.domain.model.commands.ActivateDeviceCommand;
import com.vantara.platform.iot.domain.model.commands.DeactivateDeviceCommand;
import com.vantara.platform.iot.domain.model.commands.SimulateScenarioCommand;
import com.vantara.platform.iot.domain.model.queries.GetDevicesQuery;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.IotViewer;
import com.vantara.platform.iot.domain.model.valueobjects.RancherId;
import com.vantara.platform.iot.domain.model.valueobjects.SimulationScenario;
import com.vantara.platform.iot.interfaces.rest.resources.DeviceResource;
import com.vantara.platform.iot.interfaces.rest.resources.SimulateScenarioResource;
import com.vantara.platform.iot.interfaces.rest.resources.SimulationResource;
import com.vantara.platform.iot.interfaces.rest.transform.DeviceResourceFromEntityAssembler;
import com.vantara.platform.shared.interfaces.rest.resources.ErrorResource;
import com.vantara.platform.shared.application.result.ApplicationError;
import com.vantara.platform.shared.application.result.Result;
import com.vantara.platform.shared.interfaces.rest.transform.ErrorResponseAssembler;
import com.vantara.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.Locale;
import java.util.Optional;

/**
 * Collars of the rancher: list, activate, remove and (demo only) force a simulated scenario.
 *
 * <p>Only the rancher that owns the animal manages its collar; veterinarians receive 403.</p>
 */
@RestController
@RequestMapping(value = "/api/v1/iot", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "IoT collars", description = "Activation and removal of the IoT collars of the rancher's animals")
@SecurityRequirement(name = "bearerAuth")
public class IotDevicesController {

    private final IotDeviceCommandService commandService;
    private final IotQueryService queryService;
    private final AuthenticatedIotViewer authenticatedViewer;
    private final IotAccessPolicy accessPolicy;

    public IotDevicesController(
            IotDeviceCommandService commandService,
            IotQueryService queryService,
            AuthenticatedIotViewer authenticatedViewer,
            IotAccessPolicy accessPolicy) {
        this.commandService = commandService;
        this.queryService = queryService;
        this.authenticatedViewer = authenticatedViewer;
        this.accessPolicy = accessPolicy;
    }

    @GetMapping("/devices")
    @Operation(summary = "List the collars of the rancher's animals (active and removed)")
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = DeviceResource.class)))),
            @ApiResponse(responseCode = "401", content = @Content(schema = @Schema(implementation = ErrorResource.class))),
            @ApiResponse(responseCode = "403", content = @Content(schema = @Schema(implementation = ErrorResource.class)))
    })
    public ResponseEntity<?> getDevices(Principal principal) {
        var resolution = authenticatedViewer.resolve(principal);
        if (!resolution.authenticated()) {
            return IotErrorResponses.unauthorized();
        }
        var rancher = manager(resolution.viewer());
        if (rancher.isEmpty()) {
            return IotErrorResponses.forbidden();
        }
        var devices = queryService.handle(new GetDevicesQuery(rancher.get())).stream()
                .map(DeviceResourceFromEntityAssembler::toResourceFromEntity)
                .toList();
        return ResponseEntity.ok(devices);
    }

    @PutMapping("/devices/{animalId}")
    @Operation(summary = "Activate the collar of an animal",
            description = "Idempotent. The serial is COL-<ear tag>. A removed collar is reactivated.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = DeviceResource.class))),
            @ApiResponse(responseCode = "401", content = @Content(schema = @Schema(implementation = ErrorResource.class))),
            @ApiResponse(responseCode = "403", content = @Content(schema = @Schema(implementation = ErrorResource.class))),
            @ApiResponse(responseCode = "404", description = "The animal does not exist or is not the rancher's",
                    content = @Content(schema = @Schema(implementation = ErrorResource.class)))
    })
    public ResponseEntity<?> activateDevice(Principal principal, @PathVariable String animalId) {
        var resolution = authenticatedViewer.resolve(principal);
        if (!resolution.authenticated()) {
            return IotErrorResponses.unauthorized();
        }
        var rancher = manager(resolution.viewer());
        if (rancher.isEmpty()) {
            return IotErrorResponses.forbidden();
        }
        var result = commandService.handle(new ActivateDeviceCommand(rancher.get(), new AnimalId(animalId)));
        return ResponseEntityAssembler.toResponseEntityFromResult(
                result,
                DeviceResourceFromEntityAssembler::toResourceFromEntity,
                HttpStatus.OK);
    }

    @DeleteMapping("/devices/{animalId}")
    @Operation(summary = "Remove the collar of an animal",
            description = "The animal stops being monitored; its summaries and anomaly episodes are kept.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Collar removed"),
            @ApiResponse(responseCode = "401", content = @Content(schema = @Schema(implementation = ErrorResource.class))),
            @ApiResponse(responseCode = "403", content = @Content(schema = @Schema(implementation = ErrorResource.class))),
            @ApiResponse(responseCode = "404", description = "The animal has no active collar of the rancher",
                    content = @Content(schema = @Schema(implementation = ErrorResource.class)))
    })
    public ResponseEntity<?> deactivateDevice(Principal principal, @PathVariable String animalId) {
        var resolution = authenticatedViewer.resolve(principal);
        if (!resolution.authenticated()) {
            return IotErrorResponses.unauthorized();
        }
        var rancher = manager(resolution.viewer());
        if (rancher.isEmpty()) {
            return IotErrorResponses.forbidden();
        }
        var result = commandService.handle(new DeactivateDeviceCommand(rancher.get(), new AnimalId(animalId)));
        return switch (result) {
            case Result.Success<?, ?> ignored -> ResponseEntity.noContent().build();
            case Result.Failure<?, ApplicationError> failure ->
                    ErrorResponseAssembler.toErrorResponseFromApplicationError(failure.error());
        };
    }

    @PostMapping(value = "/animals/{animalId}/simulations", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Force a demo scenario on a simulated collar",
            description = "Demo only: available while iot.simulation.enabled=true; otherwise 404.")
    @ApiResponses({
            @ApiResponse(responseCode = "202", content = @Content(schema = @Schema(implementation = SimulationResource.class))),
            @ApiResponse(responseCode = "400", content = @Content(schema = @Schema(implementation = ErrorResource.class))),
            @ApiResponse(responseCode = "401", content = @Content(schema = @Schema(implementation = ErrorResource.class))),
            @ApiResponse(responseCode = "403", content = @Content(schema = @Schema(implementation = ErrorResource.class))),
            @ApiResponse(responseCode = "404", description = "Simulation disabled or no active collar of the rancher",
                    content = @Content(schema = @Schema(implementation = ErrorResource.class)))
    })
    public ResponseEntity<?> simulateScenario(
            Principal principal,
            @PathVariable String animalId,
            @Valid @RequestBody SimulateScenarioResource resource) {
        var resolution = authenticatedViewer.resolve(principal);
        if (!resolution.authenticated()) {
            return IotErrorResponses.unauthorized();
        }
        var rancher = manager(resolution.viewer());
        if (rancher.isEmpty()) {
            return IotErrorResponses.forbidden();
        }
        var scenario = SimulationScenario.valueOf(resource.scenario().trim().toUpperCase(Locale.ROOT));
        var result = commandService.handle(new SimulateScenarioCommand(rancher.get(), new AnimalId(animalId), scenario));
        return ResponseEntityAssembler.toResponseEntityFromResult(
                result,
                accepted -> new SimulationResource(animalId, accepted.name()),
                HttpStatus.ACCEPTED);
    }

    /**
     * @return the rancher id when the viewer may manage collars
     */
    private Optional<RancherId> manager(Optional<IotViewer> viewer) {
        return viewer.filter(accessPolicy::canManageDevices).map(found -> new RancherId(found.userId()));
    }
}
