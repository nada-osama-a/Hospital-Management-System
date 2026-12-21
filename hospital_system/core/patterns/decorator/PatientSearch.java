package patterns.decorator;

import java.util.List;

import model.Patient.Patient;

// Decorator pattern: a search that returns a list of patients.
// Filters wrap another search and narrow down its results.
public interface PatientSearch {

    List<Patient> getResults();
}
