package patterns.decorator;

import model.Patient.Patient;

// Keeps patients whose name contains the text (ignoring case)
public class NameFilter extends PatientSearchDecorator {

    private String text;

    public NameFilter(PatientSearch wrapped, String text) {
        super(wrapped);
        this.text = text == null ? "" : text.trim().toLowerCase();
    }

    @Override
    protected boolean matches(Patient patient) {
        return patient.getName() != null
                && patient.getName().toLowerCase().contains(text);
    }
}
