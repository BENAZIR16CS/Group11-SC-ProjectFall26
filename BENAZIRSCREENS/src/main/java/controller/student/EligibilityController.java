package controller.student;

import java.sql.SQLException;
import javax.swing.JFrame;
import controller.shared.ValidationRules;
import model.repository.UserRepository;
import model.repository.UserStore;
import model.request.EligibilityApplicationDomain;
import view.student.StudentDashboard;

/** Validates eligibility input, asks the Model for student data, and calculates eligibility. */
public class EligibilityController {
    private static final double MIN_MERIT_CGPA = 3.00;
    private static final double MAX_NEED_BASED_MONTHLY_INCOME = 60000.00;
    private static final int MIN_NEED_BASED_SIBLINGS = 3;

    private final UserRepository users = new UserRepository();

    public String checkEligibility(
        String studentId, String email, String cgpaText,
        String incomeText, String billsText, String siblingCount,
        String marksheetPath, String feeSlipPath, boolean orphan
    ) {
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
            return "Could not verify the student account. Check XAMPP, sms_db, and MySQL Connector/J.";
        }

        error = ValidationRules.nonNegativeNumberError("CGPA", cgpaText);
        if (error != null) return error;
        double cgpa = Double.parseDouble(cgpaText.trim());
        if (cgpa > 4.00) return "CGPA must be between 0.00 and 4.00.";

        error = ValidationRules.requiredError("Marksheet (DOCX)", marksheetPath);
        if (error != null) return error;
        error = ValidationRules.documentError("Marksheet", marksheetPath);
        if (error != null) return error;

        double monthlyIncome = 0;
        double monthlyBills = 0;
        int siblings = 0;
        if (!orphan) {
            error = ValidationRules.nonNegativeNumberError("Monthly family income", incomeText);
            if (error != null) return error;
            error = ValidationRules.nonNegativeNumberError("Monthly bills", billsText);
            if (error != null) return error;
            error = ValidationRules.siblingCountError(siblingCount);
            if (error != null) return error;
            if (!"0".equals(siblingCount)) {
                error = ValidationRules.requiredError("Sibling fee slip (DOCX)", feeSlipPath);
                if (error != null) return error;
            }
            error = ValidationRules.documentError("Sibling fee slip", feeSlipPath);
            if (error != null) return error;
            monthlyIncome = Double.parseDouble(incomeText.trim());
            monthlyBills = Double.parseDouble(billsText.trim());
            siblings = "4 or more".equals(siblingCount) ? 4 : Integer.parseInt(siblingCount);
        }

        EligibilityApplicationDomain application = new EligibilityApplicationDomain(
            officialStudentId, email.trim(), cgpa, monthlyIncome, monthlyBills,
            siblingCount == null ? "" : siblingCount,
            marksheetPath.trim(), feeSlipPath == null ? "" : feeSlipPath.trim(), orphan
        );

        boolean meritCanApply = application.getCgpa() >= MIN_MERIT_CGPA;
        boolean needBasedEligible = orphan
            || (monthlyIncome <= MAX_NEED_BASED_MONTHLY_INCOME
                && siblings >= MIN_NEED_BASED_SIBLINGS);
        if (meritCanApply && needBasedEligible) {
            return "Eligible to apply for both scholarships. Merit selection uses the highest CGPA during application verification.";
        }
        if (meritCanApply) {
            return "Eligible to apply for Merit-Based Scholarship. The highest CGPA is selected during application verification.";
        }
        if (needBasedEligible) return "Eligible for Need-Based Scholarship.";
        return "Not eligible under the current code rules. Merit applications require a CGPA of at least 3.00.";
    }

    public void goBack(JFrame eligibilityScreen) {
        new StudentDashboard();
        eligibilityScreen.dispose();
    }
}
