package controller.student;

import model.domain.student.*;
import model.repository.student.ScholarshipDataStore;
import java.util.ArrayList;
import java.util.List;

// MVC Controller Class: FeedbackController (Use Case 12: View Feedback)
// Holds ALL session & feedback selection validation, delegating data retrieval to ScholarshipDataStore.
public class FeedbackController {

    private final ScholarshipDataStore dataStore;

    public FeedbackController() {
        this(ScholarshipDataStore.getInstance());
    }

    public FeedbackController(ScholarshipDataStore dataStore) {
        this.dataStore = dataStore;
    }

    public ValidationResult validateStudentSession(String studentId) {
        if (studentId == null || studentId.trim().isEmpty()) {
            return ValidationResult.fail("Logged-in Student ID is required to view feedback (NFR-04).");
        }
        return ValidationResult.ok("Session valid.");
    }

    // UC-12 Step 1: Validates session in Controller, then retrieves student's feedback from DataStore
    public List<Feedback> loadStudentFeedback(String loggedInStudentId) {
        if (dataStore == null || dataStore.getFeedbackRecords() == null) {
            throw new IllegalStateException("Feedback repository unavailable.");
        }

        ValidationResult sessionCheck = validateStudentSession(loggedInStudentId);
        if (!sessionCheck.isValid()) {
            throw new IllegalArgumentException(sessionCheck.getMessage());
        }

        return dataStore.findFeedbackForStudent(loggedInStudentId);
    }

    private final model.repository.FeedbackRepository requests =
        new model.repository.FeedbackRepository();

    public List<model.repository.FeedbackRepository.ApplicationChoice> finalApplications(String studentId) {
        if (!validateStudentSession(studentId).isValid()) return java.util.Collections.emptyList();
        try { return requests.findFinalApplications(studentId.trim()); }
        catch (java.sql.SQLException e) { throw new IllegalStateException("Could not load finalized applications.", e); }
    }

    public List<model.repository.FeedbackRepository.RequestHistory> requestHistory(String studentId) {
        if (!validateStudentSession(studentId).isValid()) return java.util.Collections.emptyList();
        try { return requests.history(studentId.trim()); }
        catch (java.sql.SQLException e) { throw new IllegalStateException("Could not load feedback replies.", e); }
    }

    public ValidationResult requestFeedback(String studentId, int applicationId, String text) {
        ValidationResult session = validateStudentSession(studentId);
        if (!session.isValid()) return session;
        String message = text == null ? "" : text.trim();
        if (applicationId <= 0) return ValidationResult.fail("Choose a finalized application.");
        if (message.isEmpty() || message.length() > 2000)
            return ValidationResult.fail("Enter a request of up to 2,000 characters.");
        try {
            requests.request(applicationId, studentId.trim(), message);
            return ValidationResult.ok("Your feedback request has been sent.");
        } catch (java.sql.SQLException e) {
            return ValidationResult.fail("Could not send the request. Please check the application and database connection.");
        }
    }

    public ValidationResult requestFeedback(String loggedInStudentId, String requestText) {
        ValidationResult sessionCheck = validateStudentSession(loggedInStudentId);
        if (!sessionCheck.isValid()) return sessionCheck;
        String message = requestText == null ? "" : requestText.trim();
        if (message.isEmpty()) return ValidationResult.fail("Write your feedback request first.");
        if (message.length() > 2000) return ValidationResult.fail("Keep your request under 2,000 characters.");
        try {
            dataStore.addFeedbackRequest(loggedInStudentId, message);
            return ValidationResult.ok("Your request has been sent.");
        } catch (RuntimeException error) {
            return ValidationResult.fail(error.getMessage());
        }
    }

    // UC-12 Step 2 & Alternative Flow: All Feedback validation lives here in Controller
    public ValidationResult validateFeedbackSelection(Feedback selected) {
        if (selected == null) {
            return ValidationResult.fail("Please click 'View Feedback' and select one of your applications first.");
        }
        if (!selected.hasFeedback()) {
            return ValidationResult.fail("No feedback provided yet!");
        }

        List<String> errors = new ArrayList<>();
        if (selected.getFeedbackId() <= 0) {
            errors.add("Feedback ID must be positive.");
        }
        if (selected.getApplicationId() <= 0) {
            errors.add("Valid Application ID is required.");
        }
        if (!errors.isEmpty()) {
            return ValidationResult.fail("Invalid feedback record:", errors);
        }
        return ValidationResult.ok("Feedback ready for display.");
    }
}

