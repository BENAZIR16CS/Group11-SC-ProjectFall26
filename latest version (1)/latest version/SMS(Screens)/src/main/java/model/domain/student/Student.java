package model.domain.student;
// Shared Domain Class: Student (Maps 1-to-1 to Student relational table)
// PK: studentId (Reg No) | FK: departmentId -> Department(departmentId)
// Holds Student data and domain functionality (input validation lives in Controllers).
public class Student {

    private String studentId;
    private int departmentId;
    private String fullName;
    private String email;
    private String departmentName;
    private String program;
    private double cgpa;
    private String familyIncome;
    private boolean hasApprovedScholarship; // BR-04 flag

    public Student(
        String studentId,
        int departmentId,
        String fullName,
        String email,
        String departmentName,
        String program,
        double cgpa,
        String familyIncome,
        boolean hasApprovedScholarship
    ) {
        this.studentId = studentId == null ? "" : studentId.trim();
        this.departmentId = departmentId;
        this.fullName = fullName == null ? "" : fullName.trim();
        this.email = email == null ? "" : email.trim();
        this.departmentName = departmentName == null ? "" : departmentName.trim();
        this.program = program == null ? "" : program.trim();
        this.cgpa = cgpa;
        this.familyIncome = familyIncome == null ? "" : familyIncome.trim();
        this.hasApprovedScholarship = hasApprovedScholarship;
    }

    // Domain functionality: checks whether student's program matches a target program
    public boolean matchesProgram(String targetProgram) {
        return targetProgram != null && program.equalsIgnoreCase(targetProgram.trim());
    }

    // Domain functionality: checks whether student meets a minimum CGPA requirement
    public boolean meetsMinCgpa(double minCgpa) {
        return cgpa >= minCgpa;
    }

    // Domain functionality: evaluates overall scholarship eligibility (BR-04, BR-05, min CGPA)
    public boolean isEligibleForScholarship(Scholarship scholarship) {
        if (scholarship == null || hasApprovedScholarship) {
            return false;
        }
        return scholarship.isAdvertised()
            && scholarship.isApplicableForProgram(program)
            && scholarship.meetsMinimumCgpa(cgpa);
    }

    public String getStudentId() { return studentId; }
    public int getDepartmentId() { return departmentId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getDepartmentName() { return departmentName; }
    public String getProgram() { return program; }
    public double getCgpa() { return cgpa; }
    public String getFamilyIncome() { return familyIncome; }
    public boolean hasApprovedScholarship() { return hasApprovedScholarship; }
    public void setHasApprovedScholarship(boolean hasApprovedScholarship) {
        this.hasApprovedScholarship = hasApprovedScholarship;
    }
}

