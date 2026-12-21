package model.Staff;

import model.user.Role;
import model.user.User;

public class Accountant extends User {

    private static final long serialVersionUID = 1L;

    public Accountant(String id, String name,
                      String username, String passwordHash) {

        super(id, name, username, passwordHash, Role.ACCOUNTANT);
    }
}