package patterns.decorator;

import java.util.ArrayList;
import java.util.List;

import model.Patient.Patient;

// Base search (no filter): returns every patient it is given
public class AllPatientsSearch implements PatientSearch {

    private List<Patient> patients;

    public AllPatientsSearch(List<Patient> patients) {
        this.patients = new ArrayList<>(patients);
    }

    @Override
    public List<Patient> getResults() {
        return new ArrayList<>(patients);
    }
}
