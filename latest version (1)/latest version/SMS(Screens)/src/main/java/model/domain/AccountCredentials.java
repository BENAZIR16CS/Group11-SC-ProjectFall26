package model.domain;

/** Account data loaded for login, including the stored password hash and salt. */
public final class AccountCredentials {
    private final int userId;
    private final String name;
    private final String email;
    private final String role;
    private final String studentId;
    private final String passwordSalt;
    private final String passwordHash;

    public AccountCredentials(
        int userId, String name, String email, String role, String studentId,
        String passwordSalt, String passwordHash
    ) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.role = role;
        this.studentId = studentId == null ? "" : studentId;
        this.passwordSalt = passwordSalt;
        this.passwordHash = passwordHash;
    }

    public int getUserId() { return userId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
    public String getStudentId() { return studentId; }
    public String getPasswordSalt() { return passwordSalt; }
    public String getPasswordHash() { return passwordHash; }
}
