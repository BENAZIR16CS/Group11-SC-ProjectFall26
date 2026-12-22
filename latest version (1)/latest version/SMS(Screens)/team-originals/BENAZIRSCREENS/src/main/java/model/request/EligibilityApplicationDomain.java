package model.request;

/** Holds the information entered on the eligibility screen. */
public class EligibilityApplicationDomain {
    private final String studentId;
    private final String email;
    private final double cgpa;
    private final double monthlyIncome;
    private final double monthlyBills;
    private final String siblingCount;
    private final String marksheetFilePath;
    private final String siblingFeeSlipFilePath;
    private final boolean orphan;

    public EligibilityApplicationDomain(
        String studentId, String email, double cgpa,
        double monthlyIncome, double monthlyBills, String siblingCount,
        String marksheetFilePath, String siblingFeeSlipFilePath, boolean orphan
    ) {
        this.studentId = studentId;
        this.email = email;
        this.cgpa = cgpa;
        this.monthlyIncome = monthlyIncome;
        this.monthlyBills = monthlyBills;
        this.siblingCount = siblingCount;
        this.marksheetFilePath = marksheetFilePath;
        this.siblingFeeSlipFilePath = siblingFeeSlipFilePath;
        this.orphan = orphan;
    }

    public String getStudentId() { return studentId; }
    public String getEmail() { return email; }
    public double getCgpa() { return cgpa; }
    public double getMonthlyIncome() { return monthlyIncome; }
    public double getMonthlyBills() { return monthlyBills; }
    public String getSiblingCount() { return siblingCount; }
    public String getMarksheetFilePath() { return marksheetFilePath; }
    public String getSiblingFeeSlipFilePath() { return siblingFeeSlipFilePath; }
    public boolean isOrphan() { return orphan; }
}
