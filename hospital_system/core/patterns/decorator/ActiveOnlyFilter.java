package patterns.decorator;

import model.Patient.Patient;

// Keeps only active patients
public class ActiveOnlyFilter extends PatientSearchDecorator {

    public ActiveOnlyFilter(PatientSearch wrapped) {
        super(wrapped);
    }

    @Override
    protected boolean matches(Patient patient) {
        return patient.isActive();
    }
}
