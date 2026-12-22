package model.domain.student;
// Shared Domain Class: CommitteeMember (Maps 1-to-1 to CommitteeMember relational table)
// PK: committeeMemberId | Holds CommitteeMember data and domain behavior (no validation logic).
public class CommitteeMember {

    private int committeeMemberId;
    private String name;
    private String roleTitle;
    private String email;

    public CommitteeMember(int committeeMemberId, String name, String roleTitle, String email) {
        this.committeeMemberId = committeeMemberId;
        this.name = name == null ? "" : name.trim();
        this.roleTitle = roleTitle == null ? "" : roleTitle.trim();
        this.email = email == null ? "" : email.trim();
    }

    public String getAuthorLabel() {
        return roleTitle.isEmpty() ? name : name + " (" + roleTitle + ")";
    }

    public int getCommitteeMemberId() { return committeeMemberId; }
    public String getName() { return name; }
    public String getRoleTitle() { return roleTitle; }
    public String getEmail() { return email; }
}

