package patterns.decorator;

import java.util.List;

import model.Patient.Patient;

public interface PatientSearch {

    List<Patient> getResults();
}
