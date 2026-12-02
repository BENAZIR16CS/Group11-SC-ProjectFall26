import javax.swing.JFrame;

/** Checks login information and opens the correct dashboard. */
public class LoginController {
    public String login(LoginDomain login, JFrame loginScreen) {
        String role = login.getRole();
        String identifier = login.getIdentifier();
        String password = login.getPassword();

        if (role.isEmpty()) {
            return "Choose Student or Committee Member.";
        }

        if (UserStore.ROLE_STUDENT.equals(role)) {
            if (identifier.isEmpty()) {
                return "Student ID is required.";
            }
            if (UserStore.canonicalStudentId(identifier) == null) {
                return "Choose a valid Student ID.";
            }
        } else if (UserStore.ROLE_COMMITTEE.equals(role)) {
            String error = emailError(identifier);
            if (error != null) return error;
        } else {
            return "Choose a valid account type.";
        }

        if (password.trim().isEmpty()) {
            return "Password is required.";
        }

        String error = UserStore.login(role, identifier, password);
        if (error != null) return error;

        if (UserStore.ROLE_STUDENT.equals(role)) {
            new StudentDashboard();
        } else {
            new CommitteeDashboard();
        }

        loginScreen.dispose();
        return null;
    }

    public void openRegistration(JFrame loginScreen) {
        new Registration();
        loginScreen.dispose();
    }

    private String emailError(String email) {
        if (email.isEmpty()) {
            return "Email is required.";
        }

        int at = email.indexOf('@');
        int dot = email.lastIndexOf('.');
        if (at <= 0 || dot < at + 2 || dot == email.length() - 1 || email.contains(" ")) {
            return "Enter an email like name@example.com.";
        }

        return null;
    }
}

