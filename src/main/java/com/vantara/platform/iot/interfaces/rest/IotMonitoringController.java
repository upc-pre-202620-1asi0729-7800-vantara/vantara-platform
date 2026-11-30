package com.vantara.platform.iot.interfaces.rest;

import com.vantara.platform.iot.application.access.IotAccessPolicy;
import com.vantara.platform.iot.application.queryservices.IotQueryService;
import com.vantara.platform.iot.domain.model.queries.GetAnimalVitalsQuery;
import com.vantara.platform.iot.domain.model.queries.GetAnomaliesQuery;
import com.vantara.platform.iot.domain.model.queries.GetIotReportQuery;
import com.vantara.platform.iot.domain.model.queries.GetMonitoringSnapshotQuery;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.AnomalySeverity;
import com.vantara.platform.iot.domain.model.valueobjects.IotViewer;
import com.vantara.platform.iot.domain.model.valueobjects.ReportPeriod;
import com.vantara.platform.iot.interfaces.rest.resources.AnimalVitalsDetailResource;
import com.vantara.platform.iot.interfaces.rest.resources.AnomalyResource;
import com.vantara.platform.iot.interfaces.rest.resources.IotReportResource;
import com.vantara.platform.iot.interfaces.rest.resources.VitalsResource;
import com.vantara.platform.iot.interfaces.rest.transform.AnomalyResourceFromEntityAssembler;
import com.vantara.platform.iot.interfaces.rest.transform.IotReportResourceFromEntityAssembler;
import com.vantara.platform.iot.interfaces.rest.transform.VitalsResourceFromEntityAssembler;
import com.vantara.platform.shared.interfaces.rest.resources.ErrorResource;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.security.Principal;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

/**
 * Live monitor, animal detail, anomaly episodes and report of the IoT collars (US030, US031, US044).
 *
 * <p>A rancher sees their own animals; a veterinarian sees the animals of their appointments (read only).</p>
 */
@RestController
@RequestMapping(value = "/api/v1/iot", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "IoT monitoring", description = "Live vital signs, anomaly episodes and reports of the IoT collars")
@SecurityRequirement(name = "bearerAuth")
public class IotMonitoringController {

    private final IotQueryService queryService;
    private final AuthenticatedIotViewer authenticatedViewer;
    private final IotAccessPolicy accessPolicy;

    public IotMonitoringController(
            IotQueryService queryService,
            AuthenticatedIotViewer authenticatedViewer,
            IotAccessPolicy accessPolicy) {
        this.queryService = queryService;
        this.authenticatedViewer = authenticatedViewer;
        this.accessPolicy = accessPolicy;
    }

    @GetMapping("/vitals")
    @Operation(summary = "Get the live vitals of every visible animal",
            description = "Animals without an active collar are listed with status NO_DEVICE and are not monitored.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = VitalsResource.class))),
            @ApiResponse(responseCode = "401", content = @Content(schema = @Schema(implementation = ErrorResource.class))),
            @ApiResponse(responseCode = "403", content = @Content(schema = @Schema(implementation = ErrorResource.class)))
    })
    public ResponseEntity<?> getVitals(Principal principal) {
        var resolution = authenticatedViewer.resolve(principal);
        if (!resolution.authenticated()) {
            return IotErrorResponses.unauthorized();
        }
        var viewer = allowed(resolution.viewer());
        if (viewer.isEmpty()) {
            return IotErrorResponses.forbidden();
        }
        var snapshot = queryService.handle(new GetMonitoringSnapshotQuery(viewer.get()));
        return ResponseEntity.ok(VitalsResourceFromEntityAssembler.toResourceFromEntity(snapshot));
    }

    @GetMapping("/animals/{animalId}/vitals")
    @Operation(summary = "Get the live detail of one animal",
            description = "Live readings (up to 60, oldest first), thresholds, status, collar and the anomaly episodes "
                    + "of the last 24 hours.")
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    content = @Content(schema = @Schema(implementation = AnimalVitalsDetailResource.class))),
            @ApiResponse(responseCode = "401", content = @Content(schema = @Schema(implementation = ErrorResource.class))),
            @ApiResponse(responseCode = "403", content = @Content(schema = @Schema(implementation = ErrorResource.class))),
            @ApiResponse(responseCode = "404", description = "The animal does not exist or is not visible",
                    content = @Content(schema = @Schema(implementation = ErrorResource.class)))
    })
    public ResponseEntity<?> getAnimalVitals(Principal principal, @PathVariable String animalId) {
        var resolution = authenticatedViewer.resolve(principal);
        if (!resolution.authenticated()) {
            return IotErrorResponses.unauthorized();
        }
        var viewer = allowed(resolution.viewer());
        if (viewer.isEmpty()) {
            return IotErrorResponses.forbidden();
        }
        return queryService.handle(new GetAnimalVitalsQuery(viewer.get(), new AnimalId(animalId)))
                .<ResponseEntity<?>>map(vitals -> ResponseEntity.ok(VitalsResourceFromEntityAssembler.toDetailResource(vitals)))
                .orElseGet(() -> IotErrorResponses.animalNotFound(animalId));
    }

    @GetMapping("/anomalies")
    @Operation(summary = "List anomaly episodes, newest first",
            description = "Optional filters: animal, detection range (ISO-8601 instants) and severity.")
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = AnomalyResource.class)))),
            @ApiResponse(responseCode = "400", content = @Content(schema = @Schema(implementation = ErrorResource.class))),
            @ApiResponse(responseCode = "401", content = @Content(schema = @Schema(implementation = ErrorResource.class))),
            @ApiResponse(responseCode = "403", content = @Content(schema = @Schema(implementation = ErrorResource.class)))
    })
    public ResponseEntity<?> getAnomalies(
            Principal principal,
            @RequestParam(required = false) String animalId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) @Schema(allowableValues = {"WARNING", "CRITICAL"}) String severity) {
        var resolution = authenticatedViewer.resolve(principal);
        if (!resolution.authenticated()) {
            return IotErrorResponses.unauthorized();
        }
        var viewer = allowed(resolution.viewer());
        if (viewer.isEmpty()) {
            return IotErrorResponses.forbidden();
        }
        var query = new GetAnomaliesQuery(
                viewer.get(),
                animalId == null || animalId.isBlank() ? null : new AnimalId(animalId),
                from,
                to,
                severity == null || severity.isBlank() ? null : AnomalySeverity.valueOf(severity.trim().toUpperCase(Locale.ROOT)));
        var anomalies = queryService.handle(query).stream()
                .map(AnomalyResourceFromEntityAssembler::toResourceFromEntity)
                .toList();
        return ResponseEntity.ok(anomalies);
    }

    @GetMapping("/reports")
    @Operation(summary = "Get the IoT report of the visible animals",
            description = "Average, maximum and minimum pulse and temperature plus the number of anomaly episodes per "
                    + "animal over the last 1, 6 or 24 hours. Includes the animals that have or had a collar.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = IotReportResource.class))),
            @ApiResponse(responseCode = "400", content = @Content(schema = @Schema(implementation = ErrorResource.class))),
            @ApiResponse(responseCode = "401", content = @Content(schema = @Schema(implementation = ErrorResource.class))),
            @ApiResponse(responseCode = "403", content = @Content(schema = @Schema(implementation = ErrorResource.class)))
    })
    public ResponseEntity<?> getReport(
            Principal principal,
            @RequestParam(defaultValue = "1h") @Schema(allowableValues = {"1h", "6h", "24h"}) String period) {
        var resolution = authenticatedViewer.resolve(principal);
        if (!resolution.authenticated()) {
            return IotErrorResponses.unauthorized();
        }
        var viewer = allowed(resolution.viewer());
        if (viewer.isEmpty()) {
            return IotErrorResponses.forbidden();
        }
        var report = queryService.handle(new GetIotReportQuery(viewer.get(), ReportPeriod.fromCode(period)));
        return ResponseEntity.ok(IotReportResourceFromEntityAssembler.toResourceFromEntity(report));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResource> handleInvalidParameter(MethodArgumentTypeMismatchException ex) {
        return IotErrorResponses.invalidParameter(ex.getName());
    }

    private Optional<IotViewer> allowed(Optional<IotViewer> viewer) {
        return viewer.filter(accessPolicy::canUseIot);
    }
}
