package sms.verify;

import sms.domain.ApplicationDomain;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.sql.SQLException;
import sms.database.ApplicationRepository;

/** Checks document reviews and records a final application verification decision. */
public class VerifyApplicationsController {
    private final List<ApplicationDomain> applications = new ArrayList<>();
    private final ApplicationRepository repository = new ApplicationRepository();
    private String databaseError = "";

    /** Loads submitted applications from MariaDB when the screen opens. */
    public VerifyApplicationsController() {
        try { applications.addAll(repository.findAllForReview()); }
        catch (SQLException error) { databaseError = readableDatabaseError(error); }
    }

    public String getDatabaseError() { return databaseError; }

    public List<ApplicationDomain> getApplications() {
        return Collections.unmodifiableList(applications);
    }

    /** Allows verification only when all documents have a Verified status. */
    public String checkBeforeVerifying(ApplicationDomain application, List<String> documentStatuses) {
        if (application == null || !applications.contains(application)) return "Select a submitted application first.";
        return application.validateVerification(documentStatuses);
    }

    /** Saves the final verified status after the View gets confirmation. */
    public String verify(ApplicationDomain application, List<String> documentStatuses, String notes) {
        String error = checkBeforeVerifying(application, documentStatuses);
        if (error != null) return error;
        try { repository.saveReview(application, documentStatuses, notes, "Completed", "Verified"); }
        catch (SQLException databaseFailure) { return readableDatabaseError(databaseFailure); }
        applyDocumentStatuses(application, documentStatuses);
        application.setFeedbackReason(notes);
        application.setStatus("Completed");
        return null;
    }

    /** Checks all document choices and notes before returning an application. */
    public String checkBeforeReturning(ApplicationDomain application, List<String> documentStatuses, String notes) {
        if (application == null || !applications.contains(application)) return "Select a submitted application first.";
        return application.validateReturnForCorrection(documentStatuses, notes);
    }

    /** Saves the correction decision after every required check passes. */
    public String returnForCorrection(ApplicationDomain application, List<String> documentStatuses, String notes) {
        String error = checkBeforeReturning(application, documentStatuses, notes);
        if (error != null) return error;
        try { repository.saveReview(application, documentStatuses, notes, "Needs Correction", "Needs Correction"); }
        catch (SQLException databaseFailure) { return readableDatabaseError(databaseFailure); }
        applyDocumentStatuses(application, documentStatuses);
        application.setFeedbackReason(notes);
        application.setStatus("Needs Correction");
        return null;
    }

    private void applyDocumentStatuses(ApplicationDomain application, List<String> statuses) {
        for (int i = 0; i < statuses.size(); i++) application.getDocuments().get(i).setReviewStatus(statuses.get(i));
    }

    private String readableDatabaseError(SQLException error) {
        return "Could not save/load application data. Check XAMPP, database schema, and settings. " + error.getMessage();
    }
}
