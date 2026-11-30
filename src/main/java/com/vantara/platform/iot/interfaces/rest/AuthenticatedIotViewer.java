package com.vantara.platform.iot.interfaces.rest;

import com.vantara.platform.iam.interfaces.acl.AuthenticatedUserIdentity;
import com.vantara.platform.iot.domain.model.valueobjects.IotViewer;
import com.vantara.platform.iot.domain.model.valueobjects.ViewerRole;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.Optional;
import java.util.Set;

/**
 * Resolves who reads IoT data from the bearer token, through the IAM facade. The client never sends its own identity.
 */
@Component
public class AuthenticatedIotViewer {

    private static final String RANCHER = "ROLE_RANCHER";
    private static final String VETERINARIAN = "ROLE_VETERINARIAN";

    private final AuthenticatedUserIdentity identity;

    public AuthenticatedIotViewer(AuthenticatedUserIdentity identity) {
        this.identity = identity;
    }

    /**
     * Outcome of resolving the principal.
     *
     * @param authenticated {@code false} when the principal has no IAM account (401)
     * @param viewer        the viewer, or empty when the account is neither rancher nor veterinarian (403)
     */
    public record Resolution(boolean authenticated, Optional<IotViewer> viewer) {
    }

    public Resolution resolve(Principal principal) {
        var userId = identity.userId(principal);
        if (userId.isEmpty()) {
            return new Resolution(false, Optional.empty());
        }
        var roles = identity.roleNames(principal).orElse(Set.of());
        // A rancher role wins: ranchers manage their own collars
        if (roles.contains(RANCHER)) {
            return new Resolution(true, Optional.of(new IotViewer(userId.get(), ViewerRole.RANCHER)));
        }
        if (roles.contains(VETERINARIAN)) {
            return new Resolution(true, Optional.of(new IotViewer(userId.get(), ViewerRole.VETERINARIAN)));
        }
        return new Resolution(true, Optional.empty());
    }
}
