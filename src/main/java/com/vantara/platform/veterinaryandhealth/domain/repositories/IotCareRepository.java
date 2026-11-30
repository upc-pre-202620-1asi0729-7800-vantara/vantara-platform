
package com.vantara.platform.veterinaryandhealth.domain.repositories;

import com.vantara.platform.veterinaryandhealth.domain.model.aggregates.IotCare;

import java.util.List;
import java.util.Optional;

public interface IotCareRepository {

    IotCare save(IotCare iotCare);

    Optional<IotCare> findByAnomalyIdAndRancherId(
            Long anomalyId,
            Long rancherId
    );

    Optional<IotCare> findByAnomalyIdAndRancherIdForUpdate(
            Long anomalyId,
            Long rancherId
    );

    List<IotCare> findAllByRancherIdAndStatus(
            Long rancherId,
            String status
    );
}
