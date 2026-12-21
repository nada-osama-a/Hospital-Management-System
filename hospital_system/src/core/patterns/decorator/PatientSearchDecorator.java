package patterns.decorator;

import java.util.List;
import java.util.stream.Collectors;

import model.Patient.Patient;

public abstract class PatientSearchDecorator implements PatientSearch {

    private PatientSearch wrapped;

    public PatientSearchDecorator(PatientSearch wrapped) {

        if (wrapped == null) {
            throw new IllegalArgumentException("Search cannot be null.");
        }

        this.wrapped = wrapped;
    }

    protected abstract boolean matches(Patient patient);

    @Override
    public List<Patient> getResults() {

        return wrapped.getResults()
                .stream()
                .filter(this::matches)
                .collect(Collectors.toList());
    }
}
