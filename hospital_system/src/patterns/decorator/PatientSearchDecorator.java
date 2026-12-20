package patterns.decorator;

import model.Patient;

import java.util.List;
import java.util.stream.Collectors;

// Wraps another search and keeps only the patients that match a filter
public abstract class PatientSearchDecorator implements PatientSearch {

    private PatientSearch wrapped;

    public PatientSearchDecorator(PatientSearch wrapped) {

        if (wrapped == null) {
            throw new IllegalArgumentException("Search cannot be null.");
        }

        this.wrapped = wrapped;
    }

    // Each filter decides which patients it keeps
    protected abstract boolean matches(Patient patient);

    @Override
    public List<Patient> getResults() {

        return wrapped.getResults()
                .stream()
                .filter(this::matches)
                .collect(Collectors.toList());
    }
}
