package com.vantara.platform.iot.application.internal.outboundservices.acl;

import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.veterinaryandhealth.interfaces.acl.VeterinaryContextFacade;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * ACL service used by the IoT bounded context to know which animals a veterinarian can see (decision D2: the animals
 * of their appointments).
 */
@Service
public class ExternalVeterinaryService {

    private final VeterinaryContextFacade veterinaryContextFacade;

    public ExternalVeterinaryService(VeterinaryContextFacade veterinaryContextFacade) {
        this.veterinaryContextFacade = veterinaryContextFacade;
    }

    /**
     * @param veterinarianUserId IAM user id of the veterinarian
     * @return the animals linked to their appointments; empty when the id is not numeric
     */
    public Set<AnimalId> animalsAssignedTo(String veterinarianUserId) {
        long veterinarianId;
        try {
            veterinarianId = Long.parseLong(veterinarianUserId);
        } catch (NumberFormatException exception) {
            return Set.of();
        }
        return veterinaryContextFacade.listAnimalIdsAssignedTo(veterinarianId).stream()
                .map(AnimalId::new)
                .collect(Collectors.toUnmodifiableSet());
    }
}
