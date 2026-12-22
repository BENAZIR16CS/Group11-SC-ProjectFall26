package controller.auth;

import java.sql.SQLException;
import javax.swing.JFrame;
import controller.shared.ValidationRules;
import model.repository.UserRepository;
import model.repository.UserStore;
import model.request.RegistrationDomain;
import model.service.PasswordHasher;
import view.auth.Login;

/** Validates registration input, asks the Model to save it, and navigates. */
public class RegistrationController {
    private final UserRepository users = new UserRepository();

    public String register(RegistrationDomain form) {
        String role = form.getRole();
        String name = form.getName();
        String email = form.getEmail();
        String password = form.getPassword();

        if (role.isEmpty()) return "Choose Student or Committee Member.";
        String error = ValidationRules.nameError(name);
        if (error != null) return error;
        error = ValidationRules.emailError(email);
        if (error != null) return error;
        error = ValidationRules.passwordError(password);
        if (error != null) return error;
        if (form.getConfirmPassword().trim().isEmpty()) return "Confirm password is required.";
        if (!password.equals(form.getConfirmPassword())) return "The two passwords do not match.";

        String studentId = null;
        if (UserStore.ROLE_STUDENT.equals(role)) {
            if (form.getStudentId().isEmpty()) return "Student ID is required.";
            studentId = ValidationRules.canonicalStudentId(form.getStudentId());
            if (studentId == null) return "This Student ID is not on the university list.";
        } else if (UserStore.ROLE_COMMITTEE.equals(role)) {
            if (!ValidationRules.approvedCommitteeEmail(email)) {
                return "This email is not approved for a committee account.";
            }
        } else {
            return "Choose a valid account type.";
        }

        try {
            if (UserStore.ROLE_STUDENT.equals(role) && users.studentIdExists(studentId)) {
                return "This Student ID is already activated. Please log in.";
            }
            if (users.emailExists(email)) return "This email is already registered. Please log in.";

            String salt = PasswordHasher.createSalt();
            String hash = PasswordHasher.hash(password, salt);
            users.createAccount(name, email, role, studentId, salt, hash);
            return null;
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("Duplicate")) {
                return "This email or Student ID is already registered.";
            }
            return "Database connection failed. Check that MySQL is running, sms_db is created, and MySQL Connector/J is available.";
        }
    }

    public void openLogin(JFrame registrationScreen) {
        new Login();
        registrationScreen.dispose();
    }
}
