package model.domain.committee;

/** Basic student information attached to an application. */
public class StudentDomain {
    // Student details are separate so applications can reuse the same data structure.
    private String registrationNumber = "";
    private String fullName = "";
    private String program = "";

    public StudentDomain() { }
    public StudentDomain(String registrationNumber, String fullName, String program) {
        setRegistrationNumber(registrationNumber); setFullName(fullName); setProgram(program);
    }
    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String value) { registrationNumber = clean(value); }
    public String getFullName() { return fullName; }
    public void setFullName(String value) { fullName = clean(value); }
    public String getProgram() { return program; }
    public void setProgram(String value) { program = clean(value); }
    private String clean(String value) { return value == null ? "" : value.trim(); }
}
