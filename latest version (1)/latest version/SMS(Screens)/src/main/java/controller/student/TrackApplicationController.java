package controller.student;

import model.domain.student.*;
import model.repository.student.ScholarshipDataStore;
import java.util.List;

// MVC Controller Class: TrackApplicationController (Use Case 6 / UC-7: Track Application Status)
// Holds ALL lookup & ownership validation and delegates record retrieval to ScholarshipDataStore.
public class TrackApplicationController {

    private final ScholarshipDataStore dataStore;

    public TrackApplicationController() {
        this(ScholarshipDataStore.getInstance());
    }

    public TrackApplicationController(ScholarshipDataStore dataStore) {
        this.dataStore = dataStore;
    }

    public ValidationResult validateLookupInputs(String studentId, String appIdText) {
        String cleanStudentId = studentId == null ? "" : studentId.trim();
        String cleanAppId = appIdText == null ? "" : appIdText.trim();

        if (cleanStudentId.isEmpty()) {
            return ValidationResult.fail("Please enter your Student ID to track your applications (NFR-04).");
        }

        if (!cleanAppId.isEmpty()) {
            try {
                int parsed = Integer.parseInt(cleanAppId);
                if (parsed <= 0) {
                    return ValidationResult.fail("Application No must be a positive integer.");
                }
            } catch (NumberFormatException ex) {
                return ValidationResult.fail(
                    "Invalid Application No. Please enter a numeric Application ID (for example: 5001)."
                );
            }
        }

        return ValidationResult.ok("Lookup parameters are valid.");
    }

    // NFR-04: Validates inputs in Controller, then calls Domain/DataStore query
    public List<Application> trackApplications(String studentId, String appIdText) {
        if (dataStore == null || dataStore.getApplications() == null) {
            throw new IllegalStateException("Application tracking service unavailable.");
        }

        ValidationResult check = validateLookupInputs(studentId, appIdText);
        if (!check.isValid()) {
            throw new IllegalArgumentException(check.getMessage());
        }

        String cleanStudentId = studentId.trim();
        Integer filterAppId = (appIdText == null || appIdText.trim().isEmpty())
            ? null
            : Integer.parseInt(appIdText.trim());

        return dataStore.findApplicationsForStudent(cleanStudentId, filterAppId);
    }

    // Checks if an Application ID exists for another student so NFR-04 ownership feedback is clear
    public boolean belongsToAnotherStudent(String studentId, String appIdText) {
        if (appIdText == null || appIdText.trim().isEmpty() || studentId == null) {
            return false;
        }
        int targetId;
        try {
            targetId = Integer.parseInt(appIdText.trim());
        } catch (NumberFormatException ex) {
            return false;
        }
        return dataStore.isApplicationOwnedByAnotherStudent(studentId, targetId);
    }
}

