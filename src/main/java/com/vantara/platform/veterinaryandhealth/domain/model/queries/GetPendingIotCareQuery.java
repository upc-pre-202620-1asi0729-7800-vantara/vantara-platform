
package com.vantara.platform.veterinaryandhealth.domain.model.queries;

/**
 * Query to retrieve pending IoT veterinary care for a rancher.
 *
 * @param rancherId authenticated rancher identifier
 */
public record GetPendingIotCareQuery(Long rancherId) {

    public GetPendingIotCareQuery {
        if (rancherId == null || rancherId <= 0) {
            throw new IllegalArgumentException("Rancher id must be valid");
        }
    }
}
