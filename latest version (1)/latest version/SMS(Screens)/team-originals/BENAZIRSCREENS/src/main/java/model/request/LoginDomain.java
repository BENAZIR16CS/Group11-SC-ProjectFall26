package model.request;

/** Holds the values entered on the Login screen. */
public class LoginDomain {
    private final String role;
    private final String identifier;
    private final String password;

    public LoginDomain(String role, String identifier, String password) {
        this.role = role == null ? "" : role.trim();
        this.identifier = identifier == null ? "" : identifier.trim();
        this.password = password == null ? "" : password;
    }

    public String getRole() {
        return role;
    }

    public String getIdentifier() {
        return identifier;
    }

    public String getPassword() {
        return password;
    }
}
