package model.request;

/** Holds the values entered on the Registration screen. */
public class RegistrationDomain {
    private final String role;
    private final String studentId;
    private final String name;
    private final String email;
    private final String password;
    private final String confirmPassword;

    public RegistrationDomain(
        String role, String studentId, String name, String email,
        String password, String confirmPassword
    ) {
        this.role = role == null ? "" : role.trim();
        this.studentId = studentId == null ? "" : studentId.trim();
        this.name = name == null ? "" : name.trim();
        this.email = email == null ? "" : email.trim();
        this.password = password == null ? "" : password;
        this.confirmPassword = confirmPassword == null ? "" : confirmPassword;
    }

    public String getRole() {
        return role;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }
}
