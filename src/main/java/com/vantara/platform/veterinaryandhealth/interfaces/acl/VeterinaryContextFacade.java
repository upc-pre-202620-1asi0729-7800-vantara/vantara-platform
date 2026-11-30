package com.vantara.platform.veterinaryandhealth.interfaces.acl;

import java.util.List;

/**
 * ACL facade that exposes the veterinary capabilities other bounded contexts need.
 *
 * <p>Published contract of the veterinary and health context: it uses only JDK types. The implementation lives in
 * {@code veterinaryandhealth.application.acl}.</p>
 */
public interface VeterinaryContextFacade {

    /**
     * Lists the animals a veterinarian can see: those linked to an appointment assigned to the veterinarian that
     * belong to the rancher of that appointment (same rule as the veterinary authorization).
     *
     * @param veterinarianId IAM user id of the veterinarian
     * @return distinct animal ids, empty for an unknown veterinarian or one without appointments
     */
    List<String> listAnimalIdsAssignedTo(Long veterinarianId);
}
