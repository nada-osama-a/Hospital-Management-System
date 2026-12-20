package patterns.decorator;

import model.Patient;

import java.util.ArrayList;
import java.util.List;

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
