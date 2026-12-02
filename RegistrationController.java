import javax.swing.JFrame;

/** Checks registration information and asks the account store to save it. */
public class RegistrationController {
    public String register(RegistrationDomain form) {
        String role = form.getRole();

        if (role.isEmpty()) {
            return "Choose Student or Committee Member.";
        }

        String name = form.getName();
        if (name.isEmpty()) {
            return "Full name is required.";
        }
        if (!name.matches("[A-Za-z ]+")) {
            return "Name can contain letters and spaces only.";
        }

        String email = form.getEmail();
        String error = emailError(email);
        if (error != null) return error;

        String password = form.getPassword();
        if (password.trim().isEmpty()) {
            return "Password is required.";
        }
        if (password.length() < 8) {
            return "Password must have at least 8 characters.";
        }
        if (!password.equals(form.getConfirmPassword())) {
            return "The two passwords do not match.";
        }

        if (UserStore.ROLE_STUDENT.equals(role)) {
            if (form.getStudentId().isEmpty()) {
                return "Student ID is required.";
            }
        } else if (!UserStore.ROLE_COMMITTEE.equals(role)) {
            return "Choose a valid account type.";
        }

        return UserStore.register(
            form.getName(), form.getEmail(), role, form.getStudentId(), password
        );
    }

    public void openLogin(JFrame registrationScreen) {
        new Login();
        registrationScreen.dispose();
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
