package controller.student;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import javax.swing.JFrame;
import controller.shared.ValidationRules;
import model.repository.UserRepository;
import view.student.StudentDashboard;

/** Validates student eligibility information and applies the category rules. */
public class EligibilityController {
    private static final double MIN_MERIT_CGPA = 3.00;
    private static final double MAX_NEED_BASED_MONTHLY_INCOME = 40000.00;
    private static final double BOTH_SCHOLARSHIPS_INCOME_LIMIT = 10000.00;

    private final UserRepository users = new UserRepository();

    public String checkEligibility(String studentId, String email, String cgpaText,
            String incomeText, String billsText, String totalFamilyMembersText, boolean orphan) {
        String error = ValidationRules.requiredError("Student ID", studentId);
        if (error != null) return error;
        String officialStudentId = ValidationRules.canonicalStudentId(studentId);
        if (officialStudentId == null) return "Choose a valid Student ID.";

        error = ValidationRules.emailError(email);
        if (error != null) return error;
        try {
            String registeredEmail = users.findStudentEmail(officialStudentId);
            if (registeredEmail == null || !registeredEmail.equalsIgnoreCase(email.trim())) {
                return "This email does not match the selected Student ID. Use the email from that student's registration.";
            }
        } catch (SQLException e) {
            return "Could not verify the student account. Check that MySQL is running, sms_db is created, and MySQL Connector/J is available.";
        }

        error = ValidationRules.nonNegativeNumberError("CGPA", cgpaText);
        if (error != null) return error;
        double cgpa = Double.parseDouble(cgpaText.trim());
        if (cgpa > 4.00) return "CGPA must be between 0.00 and 4.00.";

        double monthlyIncome = 0;
        int totalFamilyMembers = 0;
        error = ValidationRules.nonNegativeNumberError("Monthly family income", incomeText);
        if (error != null) return error;
        error = ValidationRules.nonNegativeNumberError("Monthly bills", billsText);
        if (error != null) return error;
        if (totalFamilyMembersText == null || !totalFamilyMembersText.matches("\\d{1,2}")) {
            return "Choose the total number of family members.";
        }
        totalFamilyMembers = Integer.parseInt(totalFamilyMembersText);
        if (totalFamilyMembers < 1 || totalFamilyMembers > 30) {
            return "Total family members must be between 1 and 30.";
        }
        monthlyIncome = Double.parseDouble(incomeText.trim());
        // Orphan status is stored separately as applicant information; it does not
        // bypass the income/CGPA criteria for Need-Based eligibility.

        boolean meritCanApply = cgpa > MIN_MERIT_CGPA;
        boolean needBasedEligible = monthlyIncome < MAX_NEED_BASED_MONTHLY_INCOME
            && cgpa < MIN_MERIT_CGPA;
        boolean qualifiesForBoth = monthlyIncome < BOTH_SCHOLARSHIPS_INCOME_LIMIT
            && cgpa > MIN_MERIT_CGPA;
        if (qualifiesForBoth || (meritCanApply && needBasedEligible)) {
            return "Eligible to apply for both scholarships. Merit selection uses the highest CGPA during application verification.";
        }
        if (meritCanApply) {
            return "Eligible to apply for Merit-Based Scholarship. The highest CGPA is selected during application verification.";
        }
        if (needBasedEligible) return "Eligible for Need-Based Scholarship.";
        return "Not eligible. Need-Based requires monthly family income below PKR 40,000 and CGPA below 3.00; Merit-Based requires CGPA above 3.00. Orphan status alone does not qualify an applicant.";
    }

    public void goBack(JFrame eligibilityScreen) {
        new StudentDashboard();
        eligibilityScreen.dispose();
    }

    public List<String> getEligibleCategories(String resultMessage) {
        if (resultMessage == null) return List.of();
        if (resultMessage.startsWith("Eligible to apply for both")) return Arrays.asList("Need Based", "Merit Based");
        if (resultMessage.startsWith("Eligible to apply for Merit-Based")) return List.of("Merit Based");
        if (resultMessage.startsWith("Eligible for Need-Based")) return List.of("Need Based");
        return List.of();
    }
}
