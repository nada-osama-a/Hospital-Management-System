package patterns.decorator;

import model.Patient;

import java.util.List;

// Decorator pattern: a search that returns a list of patients.
// Filters wrap another search and narrow down its results.
public interface PatientSearch {

    List<Patient> getResults();
}
