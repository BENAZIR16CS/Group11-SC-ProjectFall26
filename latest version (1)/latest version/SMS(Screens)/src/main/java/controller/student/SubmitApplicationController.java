package controller.student;

import model.domain.student.*;
import model.repository.student.ScholarshipDataStore;
import controller.shared.ValidationRules;
import model.repository.UserStore;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

// MVC Controller Class: SubmitApplicationController (Use Case 5: Submit Application)
// Holds ALL input, format, and business-rule validation for Submit Application,
// while delegating domain behavior and persistence to Scholarship, Application, and ScholarshipDataStore.
public class SubmitApplicationController {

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

    public List<String> getProgramOptions() {
        return dataStore.getProgramOptions();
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
        return program != null && dataStore.getProgramOptions().contains(program.trim());
    }

    public ValidationResult submitApplication(
        String regNo,
        String studentName,
        String email,
        String department,
        String studentProgram,
        String cgpaText,
        String selectedCategory,
        Scholarship scholarship,
        String marksheetFile,
        String billsFile,
        String incomeSlipFile,
        String statement,
        String siblingCountText,
        String siblingFeeSlipFile,
        String awardsText,
        String skillsText
    ) {
        String cleanRegNo = regNo == null ? "" : regNo.trim();
        String cleanName = studentName == null ? "" : studentName.trim();
        String cleanEmail = email == null ? "" : email.trim();
        String cleanDept = department == null ? "" : department.trim();
        String cleanProgram = studentProgram == null ? "" : studentProgram.trim();
        String cleanCgpa = cgpaText == null ? "" : cgpaText.trim();
        String cleanCategory = selectedCategory == null ? "" : selectedCategory.trim();
        String cleanMarksheet = marksheetFile == null ? "" : marksheetFile.trim();
        String cleanBills = billsFile == null ? "" : billsFile.trim();
        String cleanIncome = incomeSlipFile == null ? "" : incomeSlipFile.trim();
        String cleanSiblingCount = siblingCountText == null ? "" : siblingCountText.trim();
        String cleanSiblingFeeSlip = siblingFeeSlipFile == null ? "" : siblingFeeSlipFile.trim();
        String cleanAwards = awardsText == null ? "" : awardsText.trim();
        String cleanSkills = skillsText == null ? "" : skillsText.trim();
        UserStore.EligibilitySnapshot eligibility = UserStore.getEligibilitySnapshot(cleanRegNo);

        // 1. Flow A: Validate required fields and documents in Controller
        List<String> missingFields = new ArrayList<>();
        if (cleanRegNo.isEmpty()) missingFields.add("Registration No");
        if (cleanName.isEmpty()) missingFields.add("Student Name");
        if (cleanEmail.isEmpty()) missingFields.add("University Email");
        if (cleanDept.isEmpty()) missingFields.add("Department");
        if (cleanCgpa.isEmpty()) missingFields.add("Current CGPA");
        if (cleanCategory.isEmpty() || "Select category...".equalsIgnoreCase(cleanCategory)) missingFields.add("Scholarship Category");
        if (scholarship == null) missingFields.add("Scholarship Selection");
        if (eligibility == null || eligibility.cgpa.isEmpty()) missingFields.add("Complete the eligibility check again");
        if (eligibility != null && !cleanCgpa.equals(eligibility.cgpa)) {
            return ValidationResult.fail("Current CGPA must match the value used during the eligibility check.");
        }
        if (cleanMarksheet.isEmpty()) missingFields.add("Marksheets / Degree file");
        if (scholarship != null && scholarship.isNeedBased()) {
            if (cleanBills.isEmpty()) missingFields.add("Utility Bills file (required for Need based)");
            if (cleanIncome.isEmpty()) missingFields.add("Income Slip file (required for Need based)");
            if (cleanSiblingCount.isEmpty() || "Choose one".equalsIgnoreCase(cleanSiblingCount)) missingFields.add("Number of siblings");
            else if (!"0".equals(cleanSiblingCount) && cleanSiblingFeeSlip.isEmpty()) missingFields.add("Sibling fee slip (required when siblings are listed)");
        }

        if (!missingFields.isEmpty()) {
            return ValidationResult.fail(
                "Please fill in the missing required fields/documents (Flow A):",
                missingFields
            );
        }

        int parsedSiblingCount = 0;
        if (scholarship.isNeedBased()) {
            try {
                parsedSiblingCount = "10 or more".equalsIgnoreCase(cleanSiblingCount)
                    ? 10 : Integer.parseInt(cleanSiblingCount);
            } catch (NumberFormatException ex) {
                return ValidationResult.fail("Choose a valid number of siblings.");
            }
            if (eligibility != null && eligibility.totalFamilyMembers > 0
                    && parsedSiblingCount >= eligibility.totalFamilyMembers) {
                return ValidationResult.fail("Number of siblings cannot be greater than the total family members minus one.");
            }
        }

        if (!scholarship.isAdvertised()) {
            return ValidationResult.fail("Selected scholarship is not currently advertised (FR-13).");
        }
        if (!cleanCategory.equalsIgnoreCase(scholarship.getCategory())) {
            return ValidationResult.fail("The selected scholarship does not belong to the chosen category.");
        }
        if (!dataStore.isCurrentlyAvailableScholarshipInCategory(scholarship.getScholarshipId(), cleanCategory)) {
            return ValidationResult.fail("That scholarship is no longer available in the selected category. Refresh and choose another one.");
        }
        if (!UserStore.getEligibleCategories(cleanRegNo).contains(scholarship.getCategory())) {
            return ValidationResult.fail("Complete the eligibility check and choose a category you qualify for before applying.");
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
            formatErrors.add("Choose an enrolled program from the list (BR-02).");
        }
        if (parsedCgpa < 0.0 || parsedCgpa > 4.0) {
            formatErrors.add("Current CGPA must be between 0.00 and 4.00.");
        }
        if (!formatErrors.isEmpty()) {
            return ValidationResult.fail("Invalid Student Information (Flow B):", formatErrors);
        }

        // 3. Enforce the same allowed formats and per-file size limit used by the UI.
        String[] documentPaths = scholarship != null && scholarship.isNeedBased()
            ? new String[] {cleanMarksheet, cleanBills, cleanIncome, cleanSiblingFeeSlip}
            : new String[] {cleanMarksheet};
        String[] documentLabels = scholarship != null && scholarship.isNeedBased()
            ? new String[] {"Marksheet", "Utility Bills", "Income Slip", "Sibling fee slip"}
            : new String[] {"Marksheet"};
        for (int i = 0; i < documentPaths.length; i++) {
            String documentError = ValidationRules.documentError(documentLabels[i], documentPaths[i]);
            if (documentError != null) return ValidationResult.fail(documentError);
        }
        String totalSizeError = ValidationRules.uploadTotalSizeError(documentPaths);
        if (totalSizeError != null) return ValidationResult.fail(totalSizeError);

        // 4. Business Rules Validation (BR-04, BR-05, Minimum CGPA)
        if (dataStore.hasApprovedScholarship(cleanRegNo)) {
            return ValidationResult.fail(
                "This student already has an approved scholarship application.\nNo other scholarship is allowed (BR-04 / FR-19)."
            );
        }
        if (dataStore.hasApplicationInCategory(cleanRegNo, cleanCategory)) {
            return ValidationResult.fail("You have already submitted an application for the " + cleanCategory
                + " category. You may submit one application in the other category only if your eligibility check allows it.");
        }
        if (dataStore.hasApplicationForScholarship(cleanRegNo, scholarship.getScholarshipId())) {
            return ValidationResult.fail("You have already applied for this scholarship.");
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
        String today = getTodayFormatted();

        List<Document> docs = new ArrayList<>();
        docs.add(new Document(0, 0, "Marksheets/Degree", cleanMarksheet, true, false));
        if (scholarship.isNeedBased()) {
            docs.add(new Document(0, 0, "Bills", cleanBills, !cleanBills.isEmpty(), false));
            docs.add(new Document(0, 0, "Income Slip", cleanIncome, !cleanIncome.isEmpty(), false));
            docs.add(new Document(0, 0, "Sibling Fee Slip", cleanSiblingFeeSlip, !cleanSiblingFeeSlip.isEmpty(), false));
        }

        Application newApp = new Application(
            0,
            cleanRegNo,
            scholarship.getScholarshipId(),
            cleanName,
            cleanEmail,
            cleanDept,
            cleanProgram,
            scholarship.getName(),
            cleanCategory,
            today,
            String.format("%.2f", parsedCgpa),
            eligibility.familyIncome.isEmpty() ? "" : eligibility.familyIncome,
            "Pending",
            statement,
            true,
            "",
            today,
            docs,
            eligibility.monthlyBills,
            scholarship.isNeedBased() ? Integer.toString(parsedSiblingCount) : "",
            eligibility.totalFamilyMembers,
            eligibility.orphan,
            scholarship.isNeedBased() ? "" : cleanAwards,
            scholarship.isNeedBased() ? "" : cleanSkills
        );

        final int assignedId;
        try {
            assignedId = dataStore.addApplication(newApp);
        } catch (IllegalStateException saveError) {
            return ValidationResult.fail(saveError.getMessage());
        }

        return ValidationResult.ok(
            "Application submitted successfully!\n"
            + "Application ID: " + assignedId + "\n"
            + "Submission Date: " + today + "\n"
            + "Status: Pending (Saved to shared repository for Track & Verification)"
        );
    }
}

