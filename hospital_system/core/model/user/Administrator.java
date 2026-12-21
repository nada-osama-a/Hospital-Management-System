package model.user;

public class Administrator extends User {

    private static final long serialVersionUID = 1L;

    public Administrator(String id, String name,
                         String username, String passwordHash) {

        super(id, name, username, passwordHash, Role.ADMIN);
    }
}