package controller;

import model.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// MVC Controller Class: SubmitApplicationController (Use Case 5: Submit Application)
// Holds ALL input, format, and business-rule validation for Submit Application,
// while delegating domain behavior and persistence to Scholarship, Application, and ScholarshipDataStore.
public class SubmitApplicationController {

    private static final List<String> VALID_PROGRAMS = Arrays.asList("BS", "MS", "MPhil", "PhD");

    private final ScholarshipDataStore dataStore;

    public SubmitApplicationController() {
        this(ScholarshipDataStore.getInstance());
    }

    public SubmitApplicationController(ScholarshipDataStore dataStore) {
        this.dataStore = dataStore;
    }

    public List<Scholarship> getAdvertisedScholarships() {
        return dataStore.getAdvertisedScholarships();
    }

    public int getNextApplicationId() {
        return dataStore.peekNextApplicationId();
    }

    public String getTodayFormatted() {
        return LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    public Student findStudentProfile(String studentId) {
        return dataStore.findStudentById(studentId);
    }

    // Controller Validation Helper: checks .pdf or .docx format (FR-18)
    public boolean isSupportedDocumentFile(String fileName) {
        if (fileName == null) return false;
        String lower = fileName.trim().toLowerCase();
        return lower.endsWith(".pdf") || lower.endsWith(".docx");
    }

    // Controller Validation Helper: checks valid university email syntax
    private boolean isValidEmail(String email) {
        return email != null && !email.isEmpty() && email.contains("@") && email.contains(".");
    }

    // Controller Validation Helper: checks BR-02 allowed degree programs
    private boolean isValidProgram(String program) {
        if (program == null) return false;
        for (String p : VALID_PROGRAMS) {
            if (p.equalsIgnoreCase(program.trim())) {
                return true;
            }
        }
        return false;
    }

    public ValidationResult submitApplication(
        String regNo,
        String studentName,
        String email,
        String department,
        String studentProgram,
        String cgpaText,
        Scholarship scholarship,
        boolean eligibilityConfirmed,
        String marksheetFile,
        String idCardFile,
        String billsFile,
        String incomeSlipFile,
        String statement
    ) {
        String cleanRegNo = regNo == null ? "" : regNo.trim();
        String cleanName = studentName == null ? "" : studentName.trim();
        String cleanEmail = email == null ? "" : email.trim();
        String cleanDept = department == null ? "" : department.trim();
        String cleanProgram = studentProgram == null ? "" : studentProgram.trim();
        String cleanCgpa = cgpaText == null ? "" : cgpaText.trim();
        String cleanMarksheet = marksheetFile == null ? "" : marksheetFile.trim();
        String cleanIdCard = idCardFile == null ? "" : idCardFile.trim();
        String cleanBills = billsFile == null ? "" : billsFile.trim();
        String cleanIncome = incomeSlipFile == null ? "" : incomeSlipFile.trim();

        // 1. Flow A: Validate required fields and documents in Controller
        List<String> missingFields = new ArrayList<>();
        if (cleanRegNo.isEmpty()) missingFields.add("Registration No");
        if (cleanName.isEmpty()) missingFields.add("Student Name");
        if (cleanEmail.isEmpty()) missingFields.add("University Email");
        if (cleanDept.isEmpty()) missingFields.add("Department");
        if (cleanCgpa.isEmpty()) missingFields.add("Current CGPA");
        if (scholarship == null) missingFields.add("Scholarship Selection");
        if (!eligibilityConfirmed) missingFields.add("Eligibility Check confirmation (FR-17)");
        if (cleanMarksheet.isEmpty()) missingFields.add("Marksheets / Degree file");
        if (cleanIdCard.isEmpty()) missingFields.add("Student ID Card file");
        if (scholarship != null && scholarship.isNeedBased()) {
            if (cleanBills.isEmpty()) missingFields.add("Utility Bills file (required for Need based)");
            if (cleanIncome.isEmpty()) missingFields.add("Income Slip file (required for Need based)");
        }

        if (!missingFields.isEmpty()) {
            return ValidationResult.fail(
                "Please fill in the missing required fields/documents (Flow A):",
                missingFields
            );
        }

        if (!scholarship.isAdvertised()) {
            return ValidationResult.fail("Selected scholarship is not currently advertised (FR-13).");
        }

        // 2. Flow B: Validate email format, program enum, and CGPA range (0.00 - 4.00) in Controller
        double parsedCgpa;
        try {
            parsedCgpa = Double.parseDouble(cleanCgpa);
        } catch (NumberFormatException ex) {
            return ValidationResult.fail("Invalid CGPA. Please enter a numeric value between 0.00 and 4.00 (Flow B).");
        }

        List<String> formatErrors = new ArrayList<>();
        if (!isValidEmail(cleanEmail)) {
            formatErrors.add("Valid university email address is required (must contain '@' and '.').");
        }
        if (!isValidProgram(cleanProgram)) {
            formatErrors.add("Enrolled Program must be BS, MS, MPhil, or PhD (BR-02).");
        }
        if (parsedCgpa < 0.0 || parsedCgpa > 4.0) {
            formatErrors.add("Current CGPA must be between 0.00 and 4.00.");
        }
        if (!formatErrors.isEmpty()) {
            return ValidationResult.fail("Invalid Student Information (Flow B):", formatErrors);
        }

        // 3. Flow B / FR-18: Validate PDF or DOCX file extensions in Controller
        if (!isSupportedDocumentFile(cleanMarksheet)
            || !isSupportedDocumentFile(cleanIdCard)
            || (!cleanBills.isEmpty() && !isSupportedDocumentFile(cleanBills))
            || (!cleanIncome.isEmpty() && !isSupportedDocumentFile(cleanIncome))) {
            return ValidationResult.fail(
                "Unsupported document format. Only .pdf and .docx files are supported (FR-18)."
            );
        }

        // 4. Business Rules Validation (BR-04, BR-05, Minimum CGPA)
        if (dataStore.hasApprovedScholarship(cleanRegNo)) {
            return ValidationResult.fail(
                "This student already has an approved scholarship application.\nNo other scholarship is allowed (BR-04 / FR-19)."
            );
        }
        if (!scholarship.isApplicableForProgram(cleanProgram)) {
            return ValidationResult.fail(
                "Program mismatch: You selected program '" + cleanProgram + "', but '"
                + scholarship.getName() + "' is offered for '" + scholarship.getProgram() + "' students only (BR-05 / FR-17)."
            );
        }
        if (!scholarship.meetsMinimumCgpa(parsedCgpa)) {
            return ValidationResult.fail(
                "Eligibility Criteria not met: '" + scholarship.getName() + "' requires Minimum CGPA "
                + String.format("%.2f", scholarship.getMinCgpa()) + " (yours is " + String.format("%.2f", parsedCgpa) + ")."
            );
        }

        // 5. Validation passed -> create Domain objects and invoke Domain persistence
        int assignedId = dataStore.allocateApplicationId();
        String today = getTodayFormatted();

        List<Document> docs = new ArrayList<>();
        docs.add(new Document(dataStore.allocateDocumentId(), assignedId, "Marksheets/Degree", cleanMarksheet, true, false));
        docs.add(new Document(dataStore.allocateDocumentId(), assignedId, "Bills", cleanBills, !cleanBills.isEmpty(), false));
        docs.add(new Document(dataStore.allocateDocumentId(), assignedId, "ID Card", cleanIdCard, true, false));
        docs.add(new Document(dataStore.allocateDocumentId(), assignedId, "Income Slip", cleanIncome, !cleanIncome.isEmpty(), false));

        Application newApp = new Application(
            assignedId,
            cleanRegNo,
            scholarship.getScholarshipId(),
            cleanName,
            cleanEmail,
            cleanDept,
            cleanProgram,
            scholarship.getName(),
            scholarship.getCategory(),
            today,
            String.format("%.2f", parsedCgpa),
            scholarship.isNeedBased() ? "Submitted via Income Slip" : "N/A (Merit Category)",
            "Pending",
            statement,
            true,
            "",
            today,
            docs
        );

        dataStore.addApplication(newApp);

        return ValidationResult.ok(
            "Application submitted successfully!\n"
            + "Application ID: " + assignedId + "\n"
            + "Submission Date: " + today + "\n"
            + "Status: Pending (Saved to shared repository for Track & Verification)"
        );
    }
}
