import javax.swing.JFrame;

/** Checks form data and eligibility rules. Merit selection is done during application verification. */
public class EligibilityController {
    // Change these values here if the project rules change.
    private static final double MIN_MERIT_CGPA = 3.00;
    private static final double MAX_NEED_BASED_MONTHLY_INCOME = 60000.00;
    private static final int MIN_NEED_BASED_SIBLINGS = 3;

    public String checkEligibility(
        String studentId, String email, String cgpaText,
        String incomeText, String billsText, String siblingCount,
        String marksheetPath, String feeSlipPath, boolean orphan
    ) {
        String error = Rules.requiredError("Student ID", studentId);
        if (error != null) return error;

        String officialStudentId = UserStore.canonicalStudentId(studentId);
        if (officialStudentId == null) {
            return "Choose a valid Student ID.";
        }

        error = Rules.emailError(email);
        if (error != null) return error;

        if (!UserStore.emailMatchesStudentId(officialStudentId, email)) {
            return "This email does not match the selected Student ID. Use the email from that student's registration.";
        }

        error = Rules.nonNegativeNumberError("CGPA", cgpaText);
        if (error != null) return error;

        double cgpa = Double.parseDouble(cgpaText.trim());
        if (cgpa > 4.00) {
            return "CGPA must be between 0.00 and 4.00.";
        }

        error = Rules.requiredError("Marksheet (DOCX)", marksheetPath);
        if (error != null) return error;

        error = Rules.documentError("Marksheet", marksheetPath);
        if (error != null) return error;

        double monthlyIncome = 0;
        double monthlyBills = 0;
        int siblings = 0;

        if (!orphan) {
            error = Rules.nonNegativeNumberError("Monthly family income", incomeText);
            if (error != null) return error;

            error = Rules.nonNegativeNumberError("Monthly bills", billsText);
            if (error != null) return error;

            error = Rules.siblingCountError(siblingCount);
            if (error != null) return error;

            if (!"0".equals(siblingCount)) {
                error = Rules.requiredError("Sibling fee slip (DOCX)", feeSlipPath);
                if (error != null) return error;
            }

            error = Rules.documentError("Sibling fee slip", feeSlipPath);
            if (error != null) return error;

            monthlyIncome = Double.parseDouble(incomeText.trim());
            monthlyBills = Double.parseDouble(billsText.trim());
            siblings = "4 or more".equals(siblingCount)
                ? 4 : Integer.parseInt(siblingCount);
        }

        EligibilityApplicationDomain application = new EligibilityApplicationDomain(
            officialStudentId, email.trim(), cgpa, monthlyIncome, monthlyBills,
            siblingCount == null ? "" : siblingCount,
            marksheetPath.trim(), feeSlipPath.trim(), orphan
        );

        // This screen checks who may apply; highest-CGPA selection happens in verification.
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
        if (needBasedEligible) {
            return "Eligible for Need-Based Scholarship.";
        }
        return "Not eligible under the current code rules. Merit applications require a CGPA of at least 3.00.";
    }

    public void goBack(JFrame eligibilityScreen) {
        new StudentDashboard();
        eligibilityScreen.dispose();
    }
}
