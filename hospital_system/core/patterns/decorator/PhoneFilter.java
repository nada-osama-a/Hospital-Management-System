package patterns.decorator;

import model.Patient.Patient;

// Keeps patients whose phone number contains the text
public class PhoneFilter extends PatientSearchDecorator {

    private String text;

    public PhoneFilter(PatientSearch wrapped, String text) {
        super(wrapped);
        this.text = text == null ? "" : text.trim();
    }

    @Override
    protected boolean matches(Patient patient) {
        return patient.getPhone() != null
                && patient.getPhone().contains(text);
    }
}
