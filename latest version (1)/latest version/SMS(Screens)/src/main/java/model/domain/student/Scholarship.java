package model.domain.student;
// Domain Model Class: Scholarship (Maps to Scholarship & Advertisement tables)
// Holds Scholarship attributes and domain behavior (input validation lives in Controllers).
public class Scholarship {

    private int scholarshipId;
    private String name;
    private String category;             // BR-01: Need based or Merit based
    private String program;              // BR-02: BS, MS, MPhil, or PhD
    private String startDate;            // Advertisement start date
    private String deadline;             // Advertisement end date / deadline
    private String advertisementStatus;  // FR-13: Advertised or Not Advertised
    private double minCgpa;              // Minimum CGPA eligibility threshold
    private String eligibilityDetails;
    private String posterPath;

    public Scholarship(
        int scholarshipId,
        String name,
        String category,
        String program,
        String startDate,
        String deadline,
        String advertisementStatus,
        double minCgpa,
        String eligibilityDetails,
        String posterPath
    ) {
        this.scholarshipId = scholarshipId;
        this.name = name == null ? "" : name.trim();
        this.category = category == null ? "" : category.trim();
        this.program = program == null ? "" : program.trim();
        this.startDate = startDate == null ? "" : startDate.trim();
        this.deadline = deadline == null ? "" : deadline.trim();
        this.advertisementStatus = advertisementStatus == null ? "" : advertisementStatus.trim();
        this.minCgpa = minCgpa;
        this.eligibilityDetails = eligibilityDetails == null ? "" : eligibilityDetails.trim();
        this.posterPath = posterPath == null ? "" : posterPath.trim();
    }

    // Domain functionality: FR-13 visibility check
    public boolean isAdvertised() {
        return "Advertised".equalsIgnoreCase(advertisementStatus);
    }

    // Domain functionality: checks if scholarship is Need based
    public boolean isNeedBased() {
        return "Need based".equalsIgnoreCase(category);
    }

    // Domain functionality: BR-05 program match check
    public boolean isApplicableForProgram(String studentProgram) {
        return studentProgram != null && program.equalsIgnoreCase(studentProgram.trim());
    }

    // Domain functionality: minimum CGPA check
    public boolean meetsMinimumCgpa(double studentCgpa) {
        return studentCgpa >= minCgpa;
    }

    public int getScholarshipId() { return scholarshipId; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getProgram() { return program; }
    public String getStartDate() { return startDate; }
    public String getDeadline() { return deadline; }
    public String getAdvertisementStatus() { return advertisementStatus; }
    public double getMinCgpa() { return minCgpa; }
    public String getEligibilityDetails() { return eligibilityDetails; }
    public String getPosterPath() { return posterPath; }

    @Override
    public String toString() {
        return name + " (" + category + " - " + program + ")";
    }
}

