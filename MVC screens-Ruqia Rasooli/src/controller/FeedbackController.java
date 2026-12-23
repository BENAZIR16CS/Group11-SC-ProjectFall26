package controller;

import model.*;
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
        if (selected.getRemarks().isEmpty()) {
            errors.add("Remarks are required when feedback is published.");
        }

        if (!errors.isEmpty()) {
            return ValidationResult.fail("Invalid feedback record:", errors);
        }
        return ValidationResult.ok("Feedback ready for display.");
    }
}
