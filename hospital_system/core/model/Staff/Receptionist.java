package model.Staff;

import model.user.Role;
import model.user.User;

public class Receptionist extends User {

    private static final long serialVersionUID = 1L;

    public Receptionist(String id, String name,
                        String username, String passwordHash) {

        super(id, name, username, passwordHash, Role.RECEPTIONIST);
    }
}