package model;

public class Pharmacist extends User {

    private static final long serialVersionUID = 1L;

    public Pharmacist(String id, String name,
                      String username, String passwordHash) {

        super(id, name, username, passwordHash, Role.PHARMACIST);
    }
}