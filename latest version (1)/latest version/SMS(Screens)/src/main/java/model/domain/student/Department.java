package model.domain.student;
// Shared Domain Class: Department (Maps 1-to-1 to Department relational table)
// PK: departmentId | Holds Department data and domain behavior (no validation logic).
public class Department {

    private int departmentId;
    private String departmentName;
    private String section;
    private String offeredProgram;

    public Department(int departmentId, String departmentName, String section, String offeredProgram) {
        this.departmentId = departmentId;
        this.departmentName = departmentName == null ? "" : departmentName.trim();
        this.section = section == null ? "" : section.trim();
        this.offeredProgram = offeredProgram == null ? "" : offeredProgram.trim();
    }

    // Domain functionality: checks whether this department offers a given degree program
    public boolean offersProgram(String program) {
        return program != null && offeredProgram.equalsIgnoreCase(program.trim());
    }

    public int getDepartmentId() { return departmentId; }
    public String getDepartmentName() { return departmentName; }
    public String getSection() { return section; }
    public String getOfferedProgram() { return offeredProgram; }
}

