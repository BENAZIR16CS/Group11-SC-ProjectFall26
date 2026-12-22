package model.repository;

/** Shared role labels, allowed account lists, and the account for the current session. */
public final class UserStore {
    private UserStore() { }

    public static final String ROLE_STUDENT = "Student";
    public static final String ROLE_COMMITTEE = "Committee Member";

    public static final String[] STUDENT_IDS = {
        "2024-CS-101", "2024-CS-102", "2024-CS-103", "2024-CS-104", "2024-CS-105"
    };
    public static final String[] COMMITTEE_EMAILS = {
        "member1@example.com", "member2@example.com", "member3@example.com"
    };

    public static User currentUser;

    public static final class User {
        public final int userId;
        public final String name;
        public final String email;
        public final String role;
        public final String studentId;

        public User(int userId, String name, String email, String role, String studentId) {
            this.userId = userId;
            this.name = name;
            this.email = email;
            this.role = role;
            this.studentId = studentId == null ? "" : studentId;
        }
    }
}
