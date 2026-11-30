package com.vantara.platform.veterinaryandhealth.application.acl;

import com.vantara.platform.livestockmanagement.interfaces.acl.LivestockContextFacade;
import com.vantara.platform.veterinaryandhealth.domain.repositories.AppointmentAnimalRepository;
import com.vantara.platform.veterinaryandhealth.domain.repositories.AppointmentRepository;
import com.vantara.platform.veterinaryandhealth.interfaces.acl.VeterinaryContextFacade;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;

/**
 * Implementation of {@link VeterinaryContextFacade}. Read only. Same link rules as
 * {@code VeterinaryAuthorizationService.findAnimalsAccessibleToVeterinarian}, but only scheduled appointments count:
 * a cancelled or completed appointment no longer gives access to the animal.
 */
@Service
public class VeterinaryContextFacadeImpl implements VeterinaryContextFacade {

    private final AppointmentRepository appointments;
    private final AppointmentAnimalRepository appointmentAnimals;
    private final LivestockContextFacade livestock;

    public VeterinaryContextFacadeImpl(
            AppointmentRepository appointments,
            AppointmentAnimalRepository appointmentAnimals,
            LivestockContextFacade livestock) {
        this.appointments = appointments;
        this.appointmentAnimals = appointmentAnimals;
        this.livestock = livestock;
    }

    @Override
    public List<String> listAnimalIdsAssignedTo(Long veterinarianId) {
        if (veterinarianId == null || veterinarianId <= 0) {
            return List.of();
        }
        var animalIds = new LinkedHashSet<String>();
        appointments.findAll().stream()
                .filter(appointment -> appointment.isScheduled()
                        && veterinarianId.equals(appointment.getVeterinarianId().value()))
                .forEach(appointment -> {
                    var rancherId = String.valueOf(appointment.getRancherId().value());
                    appointmentAnimals.findAllByAppointmentId(appointment.getId()).forEach(link -> {
                        var animalId = link.getAnimalId().value();
                        if (!animalIds.contains(animalId)
                                && livestock.findAnimalById(animalId)
                                .filter(animal -> rancherId.equals(animal.rancherId()))
                                .isPresent()) {
                            animalIds.add(animalId);
                        }
                    });
                });
        return List.copyOf(animalIds);
    }
}
