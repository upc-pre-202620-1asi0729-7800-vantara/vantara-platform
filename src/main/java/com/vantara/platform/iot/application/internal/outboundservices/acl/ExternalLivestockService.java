package com.vantara.platform.iot.application.internal.outboundservices.acl;

import com.vantara.platform.iot.domain.model.valueobjects.AnimalId;
import com.vantara.platform.iot.domain.model.valueobjects.MonitoredAnimal;
import com.vantara.platform.iot.domain.model.valueobjects.RancherId;
import com.vantara.platform.livestockmanagement.interfaces.acl.AnimalRecord;
import com.vantara.platform.livestockmanagement.interfaces.acl.LivestockContextFacade;
import com.vantara.platform.livestockmanagement.interfaces.acl.LotRecord;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * ACL service used by the IoT bounded context to read animals from livestock management.
 *
 * <p>Translates the primitive records of {@link LivestockContextFacade} into {@link MonitoredAnimal} snapshots.</p>
 */
@Service("iotExternalLivestockService")
public class ExternalLivestockService {

    private static final Comparator<MonitoredAnimal> BY_EAR_TAG =
            Comparator.comparing(animal -> animal.earTag() == null ? "" : animal.earTag());

    private final LivestockContextFacade livestockContextFacade;

    public ExternalLivestockService(LivestockContextFacade livestockContextFacade) {
        this.livestockContextFacade = livestockContextFacade;
    }

    /**
     * @return the animal, or empty when it does not exist
     */
    public Optional<MonitoredAnimal> findAnimal(AnimalId animalId) {
        return livestockContextFacade.findAnimalById(animalId.animalId())
                .map(record -> toMonitoredAnimal(record, lotNamesOf(record.rancherId())));
    }

    /**
     * @return the animals of the rancher, ordered by ear tag
     */
    public List<MonitoredAnimal> listAnimalsOf(RancherId rancherId) {
        var lotNames = lotNamesOf(rancherId.rancherId());
        return livestockContextFacade.listAnimalsOf(rancherId.rancherId()).stream()
                .map(record -> toMonitoredAnimal(record, lotNames))
                .sorted(BY_EAR_TAG)
                .toList();
    }

    /**
     * @return the existing animals among the given ids, ordered by ear tag
     */
    public List<MonitoredAnimal> findAnimals(Collection<AnimalId> animalIds) {
        var lotNamesByRancher = new HashMap<String, Map<String, String>>();
        return animalIds.stream()
                .distinct()
                .map(id -> livestockContextFacade.findAnimalById(id.animalId()))
                .flatMap(Optional::stream)
                .map(record -> toMonitoredAnimal(record,
                        lotNamesByRancher.computeIfAbsent(record.rancherId(), this::lotNamesOf)))
                .sorted(BY_EAR_TAG)
                .toList();
    }

    private Map<String, String> lotNamesOf(String rancherId) {
        if (rancherId == null || rancherId.isBlank()) {
            return Map.of();
        }
        return livestockContextFacade.listLotsOf(rancherId).stream()
                .collect(Collectors.toMap(LotRecord::id, LotRecord::name, (first, second) -> first));
    }

    private static MonitoredAnimal toMonitoredAnimal(AnimalRecord record, Map<String, String> lotNames) {
        return new MonitoredAnimal(
                new AnimalId(record.id()),
                new RancherId(record.rancherId()),
                record.earTag(),
                record.name(),
                record.lotId(),
                record.lotId() == null ? null : lotNames.get(record.lotId()),
                record.breed(),
                record.birthDate());
    }
}
