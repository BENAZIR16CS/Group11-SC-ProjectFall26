package model.domain.committee;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Application data used by the verification screen and future screens. */
public class ApplicationDomain {
    // Keep application information here so Views do not own or store project data.
    private int applicationId;
    private String applicationNumber = "";
    private String scholarshipName = "";
    private LocalDate submittedOn;
    private String status = "Submitted";
    // These values are snapshots of what the student submitted for this application.
    private BigDecimal cgpa;
    private BigDecimal familyIncome;
    private BigDecimal monthlyBills;
    private String siblingCount = "";
    private boolean orphan;
    // This is the reason from the latest feedback record, not an applications column.
    private String feedbackReason = "";
    private StudentDomain student = new StudentDomain();
    private final List<SupportingDocumentDomain> documents = new ArrayList<>();

    public ApplicationDomain(String number, String scholarship, LocalDate submitted, StudentDomain student) {
        // The constructor receives the related student and application details together.
        setApplicationNumber(number); setScholarshipName(scholarship); setSubmittedOn(submitted); setStudent(student);
    }
    /** Database-aware constructor used when loading a saved application row. */
    public ApplicationDomain(int id, String number, String scholarship, LocalDate submitted, StudentDomain student) {
        this(number, scholarship, submitted, student);
        setApplicationId(id);
    }
    public int getApplicationId() { return applicationId; }
    public void setApplicationId(int value) { applicationId = Math.max(0, value); }
    public String getApplicationNumber() { return applicationNumber; }
    public void setApplicationNumber(String value) { applicationNumber = clean(value); }
    public String getScholarshipName() { return scholarshipName; }
    public void setScholarshipName(String value) { scholarshipName = clean(value); }
    public LocalDate getSubmittedOn() { return submittedOn; }
    public void setSubmittedOn(LocalDate value) { submittedOn = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status = clean(value); }
    public BigDecimal getCgpa() { return cgpa; }
    public void setCgpa(BigDecimal value) { cgpa = value; }
    public BigDecimal getFamilyIncome() { return familyIncome; }
    public void setFamilyIncome(BigDecimal value) { familyIncome = value; }
    public BigDecimal getMonthlyBills() { return monthlyBills; }
    public void setMonthlyBills(BigDecimal value) { monthlyBills = value; }
    public String getSiblingCount() { return siblingCount; }
    public void setSiblingCount(String value) { siblingCount = clean(value); }
    public boolean isOrphan() { return orphan; }
    public void setOrphan(boolean value) { orphan = value; }
    public String getFeedbackReason() { return feedbackReason; }
    public void setFeedbackReason(String value) { feedbackReason = clean(value); }
    public StudentDomain getStudent() { return student; }
    public void setStudent(StudentDomain value) { student = value == null ? new StudentDomain() : value; }
    /** Views can inspect the document list, while only this domain can add documents. */
    public List<SupportingDocumentDomain> getDocuments() { return Collections.unmodifiableList(documents); }
    public void addDocument(SupportingDocumentDomain document) { if (document != null) documents.add(document); }

    /** Checks the application and all document choices before final verification. */
    public String validateVerification(List<String> documentStatuses) {
        String error = validateCanBeReviewed();
        if (error != null) return error;
        if (documents.isEmpty()) return "This application has no uploaded documents to review.";
        if (!hasOneStatusForEachDocument(documentStatuses)) return "Review every listed document first.";
        for (String documentStatus : documentStatuses) {
            if ("Not Reviewed".equals(documentStatus)) return "Review every document before verifying the application.";
            if (!"Verified".equals(documentStatus))
                return "Every document must be marked Verified before you can verify the application.";
        }
        return null;
    }

    /** Checks the document choices and explanation before returning an application. */
    public String validateReturnForCorrection(List<String> documentStatuses, String notes) {
        String error = validateCanBeReviewed();
        if (error != null) return error;
        if (documents.isEmpty()) return "This application has no uploaded documents to review.";
        if (!hasOneStatusForEachDocument(documentStatuses)) return "Review every listed document first.";

        boolean hasCorrection = false;
        for (String documentStatus : documentStatuses) {
            if ("Not Reviewed".equals(documentStatus)) return "Review every document before returning the application.";
            if ("Needs Correction".equals(documentStatus)) hasCorrection = true;
            else if (!"Verified".equals(documentStatus)) return "Choose a valid status for every document.";
        }
        if (!hasCorrection) return "Mark at least one document Needs Correction first.";
        if (notes == null || notes.trim().isEmpty()) return "Add a note explaining what the student needs to correct.";
        return null;
    }

    /** Application lifecycle rule shared by both review decisions. */
    private String validateCanBeReviewed() {
        if (!"Submitted".equals(status) && !"Needs Correction".equals(status))
            return "This application has already been reviewed.";
        return null;
    }

    /** A decision must include exactly one review choice for each stored document. */
    private boolean hasOneStatusForEachDocument(List<String> documentStatuses) {
        return documentStatuses != null && documentStatuses.size() == documents.size();
    }

    private String clean(String value) { return value == null ? "" : value.trim(); }
}
