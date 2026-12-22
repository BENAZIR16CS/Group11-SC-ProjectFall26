package controller.auth;

import java.sql.SQLException;
import javax.swing.JFrame;
import controller.shared.ValidationRules;
import model.domain.AccountCredentials;
import model.repository.UserRepository;
import model.repository.UserStore;
import model.request.LoginDomain;
import model.service.PasswordHasher;
import view.auth.Registration;
import view.committee.CommitteeDashboard;
import view.student.StudentDashboard;

/** Validates login input, asks the Model for the account, and navigates. */
public class LoginController {
    private final UserRepository users = new UserRepository();

    public String login(LoginDomain login, JFrame loginScreen) {
        String role = login.getRole();
        String identifier = login.getIdentifier();
        String password = login.getPassword();

        if (role.isEmpty()) return "Choose Student or Committee Member.";

        if (UserStore.ROLE_STUDENT.equals(role)) {
            if (identifier.isEmpty()) return "Student ID is required.";
            identifier = ValidationRules.canonicalStudentId(identifier);
            if (identifier == null) return "Choose a valid Student ID.";
        } else if (UserStore.ROLE_COMMITTEE.equals(role)) {
            String error = ValidationRules.emailError(identifier);
            if (error != null) return error;
        } else {
            return "Choose a valid account type.";
        }

        if (password.trim().isEmpty()) return "Password is required.";

        try {
            AccountCredentials account = users.findLoginAccount(role, identifier);
            if (account == null || !PasswordHasher.matches(
                    password, account.getPasswordSalt(), account.getPasswordHash())) {
                return (UserStore.ROLE_STUDENT.equals(role) ? "Incorrect Student ID" : "Incorrect email")
                        + " or password. If you have not activated your account yet, use the link below.";
            }

            UserStore.currentUser = new UserStore.User(
                account.getUserId(), account.getName(), account.getEmail(),
                account.getRole(), account.getStudentId()
            );
        } catch (SQLException e) {
            return "Database connection failed. Check that MySQL is running, sms_db is created, and MySQL Connector/J is available.";
        }

        if (UserStore.ROLE_STUDENT.equals(role)) new StudentDashboard();
        else new CommitteeDashboard();
        loginScreen.dispose();
        return null;
    }

    public void openRegistration(JFrame loginScreen) {
        new Registration();
        loginScreen.dispose();
    }
}
