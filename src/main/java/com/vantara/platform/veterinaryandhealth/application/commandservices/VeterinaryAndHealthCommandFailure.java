
package com.vantara.platform.veterinaryandhealth.application.commandservices;

/**
 * Expected business failures returned by veterinary and health commands.
 */
public sealed interface VeterinaryAndHealthCommandFailure
        permits VeterinaryAndHealthCommandFailure.AppointmentNotFound,
        VeterinaryAndHealthCommandFailure.MedicalRecordNotFound,
        VeterinaryAndHealthCommandFailure.MedicationNotFound,
        VeterinaryAndHealthCommandFailure.InvalidAppointmentStatus,
        VeterinaryAndHealthCommandFailure.IotCareNotFound,
        VeterinaryAndHealthCommandFailure.IotCareNotPending,
        VeterinaryAndHealthCommandFailure.VeterinarianNotEligible {

    record AppointmentNotFound(String appointmentId)
            implements VeterinaryAndHealthCommandFailure {
    }

    record MedicalRecordNotFound(String medicalRecordId)
            implements VeterinaryAndHealthCommandFailure {
    }

    record MedicationNotFound(String medicationId)
            implements VeterinaryAndHealthCommandFailure {
    }

    record InvalidAppointmentStatus(String detail)
            implements VeterinaryAndHealthCommandFailure {
    }

    record IotCareNotFound(Long anomalyId)
            implements VeterinaryAndHealthCommandFailure {
    }

    record IotCareNotPending(Long anomalyId)
            implements VeterinaryAndHealthCommandFailure {
    }

    record VeterinarianNotEligible(Long veterinarianId)
            implements VeterinaryAndHealthCommandFailure {
    }
}
