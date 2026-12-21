package patterns.facade;

import exception.HospitalException;
import exception.ValidationException;
import model.Appointment.Appointment;
import model.Appointment.AppointmentStatus;
import model.Clinical.Consultation;
import model.Clinical.MedicalTestRequest;
import model.Patient.PatientQueueStatus;
import model.Patient.QueueEntry;
import model.Patient.VitalSigns;
import model.Pharmacy.Prescription;
import model.user.User;
import service.ConsultationService;
import service.patient.PatientQueueService;

import java.time.LocalDateTime;
import java.util.List;

import java.math.BigDecimal;

public class ConsultationFacade {

    private final ConsultationService consultationService;
    private final PatientQueueService queueService;

    public ConsultationFacade(ConsultationService consultationService,
                              PatientQueueService queueService) {

        this.consultationService = consultationService;
        this.queueService = queueService;
    }

    public Consultation startConsultation(User actor, String queueEntryId,
                                          String diagnosis, String notes,
                                          BigDecimal consultationFee)
            throws HospitalException {

        QueueEntry entry = queueService.findEntryById(queueEntryId);
        PatientQueueStatus previousStatus = entry.getStatus();

        try {
            return consultationService.conductConsultation(
                    actor, queueEntryId, diagnosis, notes, consultationFee);
        } catch (Exception e) {
            try {
                entry.setStatus(previousStatus);
            } catch (Exception ex) {
            }
            throw new HospitalException(
                    "Failed to start consultation: " + e.getMessage(), e);
        }
    }

    public List<Consultation> getPatientHistory(String patientId)
            throws HospitalException {

        return consultationService.getConsultationsByPatient(patientId);
    }

    public void saveVitals(User actor, String consultationId,
                           double temperature, int systolicBP, int diastolicBP,
                           int heartRate, int respiratoryRate, int oxygenSaturation,
                           double weight, LocalDateTime recordedAt)
            throws HospitalException {

        VitalSigns vitalSigns = new VitalSigns(
                temperature, systolicBP, diastolicBP,
                heartRate, respiratoryRate, oxygenSaturation,
                weight, recordedAt
        );
        consultationService.recordVitalSigns(consultationId, vitalSigns);
    }

    public MedicalTestRequest requestTest(User actor, String consultationId,
                                          String testName, String notes)
            throws HospitalException {

        return consultationService.requestTest(consultationId, testName, notes);
    }

    public Prescription addPrescription(User actor, String consultationId,
                                        String medicationId, String medicationName,
                                        String dosage, String instructions,
                                        int quantity)
            throws HospitalException {

        return consultationService.issuePrescription(
                actor, consultationId, medicationId, medicationName,
                dosage, instructions, quantity);
    }

    public void completeVisit(User actor, String entryId)
            throws HospitalException {

        QueueEntry entry = queueService.findEntryById(entryId);
        PatientQueueStatus previousStatus = entry.getStatus();
        LocalDateTime previousCompletedAt = entry.getCompletedAt();

        String appointmentId = entry.getAppointmentId();
        Appointment previousAppointment = null;
        AppointmentStatus previousAppointmentStatus = null;
        if (appointmentId != null) {
            previousAppointment = consultationService.findAppointmentById(appointmentId);
            previousAppointmentStatus = previousAppointment.getStatus();
        }

        try {
            consultationService.completeConsultation(actor, entryId);
        } catch (Exception e) {
            try {
                entry.setStatus(previousStatus);
                entry.setCompletedAt(previousCompletedAt);
            } catch (Exception ex) {
            }
            if (previousAppointment != null
                    && previousAppointmentStatus != null) {
                try {
                    previousAppointment.setStatus(previousAppointmentStatus);
                } catch (Exception ex) {
                }
            }
            throw new HospitalException(
                    "Failed to complete visit: " + e.getMessage(), e);
        }
    }
}
