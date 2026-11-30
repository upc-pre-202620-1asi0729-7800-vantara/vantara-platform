package com.vantara.platform.iot.application.access;

import com.vantara.platform.iot.domain.model.valueobjects.IotViewer;
import org.springframework.stereotype.Component;

/**
 * Single access check of the IoT context.
 *
 * <p>Today every authenticated rancher or veterinarian can use IoT. When the paid plan flow exists (decision D10),
 * only this class changes to ask {@code payments} through an ACL facade; the rest of IoT stays as it is.</p>
 */
@Component
public class IotAccessPolicy {

    /**
     * @return {@code true} when the viewer may read IoT data
     */
    public boolean canUseIot(IotViewer viewer) {
        return viewer != null;
    }

    /**
     * @return {@code true} when the viewer may activate and remove collars (ranchers only)
     */
    public boolean canManageDevices(IotViewer viewer) {
        return canUseIot(viewer) && viewer.isRancher();
    }
}
