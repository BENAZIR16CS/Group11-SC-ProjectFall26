package model.domain.student;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDateTime;

// Shared Domain Class: Application (Maps 1-to-1 to Application relational table)
// PK: applicationId | FKs: studentId -> Student(studentId), scholarshipId -> Scholarship(scholarshipId)
// Holds Application state and core domain workflow functionality (validation lives in Controllers).
public class Application {

    private int applicationId;
    private String studentId;        // FK -> Student
    private int scholarshipId;       // FK -> Scholarship
    private String studentName;
    private String email;
    private String department;
    private String program;
    private String scholarshipName;
    private String category;
    private String submissionDate;
    private String cgpa;
    private String familyIncome;
    private String monthlyBills;
    private String siblingCount;
    private int totalFamilyMembers;
    private boolean orphan;
    private String awards;
    private String skills;
    private String status;
    private String statement;
    private boolean eligibilityVerified;
    private String committeeNotes;
    private String lastUpdated;
    private List<Document> documents;
    private LocalDateTime interviewStartsAt;
    private LocalDateTime interviewEndsAt;
    private String interviewLink = "";

    public Application(
        int applicationId,
        String studentId,
        int scholarshipId,
        String studentName,
        String email,
        String department,
        String program,
        String scholarshipName,
        String category,
        String submissionDate,
        String cgpa,
        String familyIncome,
        String status,
        String statement,
        boolean eligibilityVerified,
        String committeeNotes,
        String lastUpdated,
        List<Document> documents
    ) {
        this(applicationId, studentId, scholarshipId, studentName, email, department, program,
            scholarshipName, category, submissionDate, cgpa, familyIncome, status, statement,
            eligibilityVerified, committeeNotes, lastUpdated, documents, "", "", 0, false, "", "");
    }

    public Application(
        int applicationId, String studentId, int scholarshipId, String studentName, String email,
        String department, String program, String scholarshipName, String category, String submissionDate,
        String cgpa, String familyIncome, String status, String statement, boolean eligibilityVerified,
        String committeeNotes, String lastUpdated, List<Document> documents, String monthlyBills,
        String siblingCount, int totalFamilyMembers, boolean orphan, String awards, String skills
    ) {
        this.applicationId = applicationId;
        this.studentId = studentId == null ? "" : studentId.trim();
        this.scholarshipId = scholarshipId;
        this.studentName = studentName == null ? "" : studentName.trim();
        this.email = email == null ? "" : email.trim();
        this.department = department == null ? "" : department.trim();
        this.program = program == null ? "" : program.trim();
        this.scholarshipName = scholarshipName == null ? "" : scholarshipName.trim();
        this.category = category == null ? "" : category.trim();
        this.submissionDate = submissionDate == null ? "" : submissionDate.trim();
        this.cgpa = cgpa == null ? "" : cgpa.trim();
        this.familyIncome = familyIncome == null ? "" : familyIncome.trim();
        this.monthlyBills = monthlyBills == null ? "" : monthlyBills.trim();
        this.siblingCount = siblingCount == null ? "" : siblingCount.trim();
        this.totalFamilyMembers = totalFamilyMembers;
        this.orphan = orphan;
        this.awards = awards == null ? "" : awards.trim();
        this.skills = skills == null ? "" : skills.trim();
        this.status = status == null ? "Pending" : status.trim();
        this.statement = statement == null ? "" : statement.trim();
        this.eligibilityVerified = eligibilityVerified;
        this.committeeNotes = committeeNotes == null ? "" : committeeNotes.trim();
        this.lastUpdated = lastUpdated == null ? this.submissionDate : lastUpdated.trim();
        this.documents = documents == null ? new ArrayList<>() : new ArrayList<>(documents);
    }

    // Domain functionality: ownership check for NFR-04
    public boolean belongsToStudent(String targetStudentId) {
        return targetStudentId != null && studentId.equalsIgnoreCase(targetStudentId.trim());
    }

    // Domain functionality: checks whether supporting documents are attached
    public boolean hasDocumentsLoaded() {
        return documents != null && !documents.isEmpty();
    }

    // Domain functionality: checks required documents based on scholarship category
    public boolean hasMissingDocuments() {
        if (!hasDocumentsLoaded()) {
            return true;
        }
        boolean hasMarksheet = false;
        boolean hasBills = false;
        boolean hasIncomeSlip = false;
        boolean hasSiblingFeeSlip = false;

        for (Document doc : documents) {
            if (!doc.isUploaded()) continue;
            if ("Marksheets/Degree".equalsIgnoreCase(doc.getDocumentType())) hasMarksheet = true;
            if ("Bills".equalsIgnoreCase(doc.getDocumentType())) hasBills = true;
            if ("Income Slip".equalsIgnoreCase(doc.getDocumentType())) hasIncomeSlip = true;
            if ("Sibling Fee Slip".equalsIgnoreCase(doc.getDocumentType())) hasSiblingFeeSlip = true;
        }

        if (!hasMarksheet) {
            return true;
        }
        if ("Need based".equalsIgnoreCase(category)) {
            return !hasBills || !hasIncomeSlip
                || (!siblingCount.isEmpty() && !"0".equals(siblingCount) && !hasSiblingFeeSlip);
        }
        return false;
    }

    // Domain functionality: builds human-readable summary of all attached documents
    public String getDocumentsSummary() {
        if (!hasDocumentsLoaded()) {
            return "No documents uploaded.";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < documents.size(); i++) {
            Document doc = documents.get(i);
            String type = doc.getDocumentType();
            boolean needBased = "Need based".equalsIgnoreCase(category);
            boolean required = "Marksheets/Degree".equalsIgnoreCase(type)
                || (needBased && ("Bills".equalsIgnoreCase(type) || "Income Slip".equalsIgnoreCase(type)))
                || (needBased && "Sibling Fee Slip".equalsIgnoreCase(type)
                    && !siblingCount.isEmpty() && !"0".equals(siblingCount));
            sb.append(doc.getDocumentType()).append(": ").append(doc.getDisplaySummary(required));
            if (i < documents.size() - 1) {
                sb.append("\n");
            }
        }
        return sb.toString();
    }

    // Domain functionality: marks application & its uploaded documents as Verified
    public void markAsVerified(String notes, String updatedDate) {
        for (Document doc : documents) {
            doc.markVerified();
        }
        this.eligibilityVerified = true;
        this.status = "Verified";
        this.committeeNotes = notes == null ? "" : notes.trim();
        this.lastUpdated = updatedDate == null ? this.lastUpdated : updatedDate.trim();
    }

    // Domain functionality: marks application as Incomplete due to missing documents
    public void markAsIncomplete(String notes, String updatedDate) {
        this.eligibilityVerified = false;
        this.status = "Incomplete";
        this.committeeNotes = notes == null ? "" : notes.trim();
        this.lastUpdated = updatedDate == null ? this.lastUpdated : updatedDate.trim();
    }

    // Domain functionality: marks application as Needs Clarification
    public void markAsNeedsClarification(String notes, String updatedDate) {
        this.status = "Needs Clarification";
        this.committeeNotes = notes == null ? "" : notes.trim();
        this.lastUpdated = updatedDate == null ? this.lastUpdated : updatedDate.trim();
    }

    // Domain functionality: computes FR-26 progression stage index (1..4)
    public int getStageIndex() {
        if ("Approved".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status)) return 4;
        if ("Verified".equalsIgnoreCase(status)) return 3;
        if ("Incomplete".equalsIgnoreCase(status) || "Needs Clarification".equalsIgnoreCase(status)) return 2;
        return 1;
    }

    // Domain functionality: computes FR-26 progression stage label
    public String getStageLabel() {
        if ("Approved".equalsIgnoreCase(status)) return "4. Selected / Approved";
        if ("Rejected".equalsIgnoreCase(status)) return "4. Decision Finalized (Rejected)";
        if ("Verified".equalsIgnoreCase(status)) return "3. Under Review / Verified";
        if ("Incomplete".equalsIgnoreCase(status)) return "2. Action Required (Incomplete)";
        if ("Needs Clarification".equalsIgnoreCase(status)) return "2. Action Required (Clarification)";
        return "1. Submitted";
    }

    // Domain functionality: computes default tracking remarks based on application status
    public String getTrackingRemarks() {
        if (!committeeNotes.isEmpty()) {
            return committeeNotes;
        }
        if ("Approved".equalsIgnoreCase(status)) {
            return "Congratulations! Your application has been Approved. Per BR-04, no additional scholarship applications are allowed.";
        }
        if ("Verified".equalsIgnoreCase(status)) {
            return "Documents and eligibility verified by the Scholarship Committee. Awaiting online interview schedule.";
        }
        return "Your application has been submitted and is waiting for Scholarship Committee verification.";
    }

    public int getApplicationId() { return applicationId; }
    /** Stable display number shared with committee views; the student's registration ID remains separate. */
    public String getApplicationNumber() { return String.format(java.util.Locale.ROOT, "APP-%06d", applicationId); }
    public String getStudentId() { return studentId; }
    public int getScholarshipId() { return scholarshipId; }
    public String getStudentName() { return studentName; }
    public String getEmail() { return email; }
    public String getDepartment() { return department; }
    public String getProgram() { return program; }
    public String getScholarshipName() { return scholarshipName; }
    public String getCategory() { return category; }
    public String getSubmissionDate() { return submissionDate; }
    public String getCgpa() { return cgpa; }
    public String getFamilyIncome() { return familyIncome; }
    public String getMonthlyBills() { return monthlyBills; }
    public String getSiblingCount() { return siblingCount; }
    public int getTotalFamilyMembers() { return totalFamilyMembers; }
    public boolean isOrphan() { return orphan; }
    public String getAwards() { return awards; }
    public String getSkills() { return skills; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getStatement() { return statement; }
    public boolean isEligibilityVerified() { return eligibilityVerified; }
    public void setEligibilityVerified(boolean eligibilityVerified) { this.eligibilityVerified = eligibilityVerified; }
    public String getCommitteeNotes() { return committeeNotes; }
    public void setCommitteeNotes(String committeeNotes) { this.committeeNotes = committeeNotes; }
    public String getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(String lastUpdated) { this.lastUpdated = lastUpdated; }
    public List<Document> getDocuments() { return documents; }
    public LocalDateTime getInterviewStartsAt() { return interviewStartsAt; }
    public LocalDateTime getInterviewEndsAt() { return interviewEndsAt; }
    public String getInterviewLink() { return interviewLink; }
    public void setInterviewSchedule(LocalDateTime startsAt, LocalDateTime endsAt, String link) {
        this.interviewStartsAt = startsAt;
        this.interviewEndsAt = endsAt;
        this.interviewLink = link == null ? "" : link.trim();
    }
}

