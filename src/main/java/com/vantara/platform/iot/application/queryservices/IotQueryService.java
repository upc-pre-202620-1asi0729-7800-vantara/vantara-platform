package com.vantara.platform.iot.application.queryservices;

import com.vantara.platform.iot.domain.model.aggregates.IotAnomaly;
import com.vantara.platform.iot.domain.model.aggregates.IotDevice;
import com.vantara.platform.iot.domain.model.queries.GetAnimalVitalsQuery;
import com.vantara.platform.iot.domain.model.queries.GetAnomaliesQuery;
import com.vantara.platform.iot.domain.model.queries.GetDevicesQuery;
import com.vantara.platform.iot.domain.model.queries.GetIotReportQuery;
import com.vantara.platform.iot.domain.model.queries.GetMonitoringSnapshotQuery;
import com.vantara.platform.iot.domain.model.valueobjects.AnimalVitals;
import com.vantara.platform.iot.domain.model.valueobjects.IotReport;
import com.vantara.platform.iot.domain.model.valueobjects.MonitoringSnapshot;

import java.util.List;
import java.util.Optional;

/**
 * Read side of the IoT context. Every query is scoped to the animals the viewer can see: a rancher sees their own
 * animals, a veterinarian the animals of their appointments.
 */
public interface IotQueryService {

    MonitoringSnapshot handle(GetMonitoringSnapshotQuery query);

    /**
     * @return empty when the animal does not exist or the viewer cannot see it
     */
    Optional<AnimalVitals> handle(GetAnimalVitalsQuery query);

    /**
     * @return episodes newest first; empty when a requested animal is not visible
     */
    List<IotAnomaly> handle(GetAnomaliesQuery query);

    IotReport handle(GetIotReportQuery query);

    /**
     * @return the collars of the rancher with their live connection data
     */
    List<IotDevice> handle(GetDevicesQuery query);
}
