package model.domain.student;
// Shared Domain Class: Feedback (Maps 1-to-1 to Feedback relational table)
// PK: feedbackId | FKs: applicationId -> Application(applicationId), committeeMemberId -> CommitteeMember(committeeMemberId)
// Holds Feedback state and domain behavior (validation lives in FeedbackController).
public class Feedback {

    private int feedbackId;
    private int applicationId;      // FK -> Application
    private int committeeMemberId;  // FK -> CommitteeMember
    private String studentId;
    private String studentName;
    private String scholarshipName;
    private String category;
    private String decision;
    private String interviewScore;
    private String feedbackDate;
    private String writer;
    private boolean feedbackExists;
    private String goodPoints;
    private String remarks;

    public Feedback(
        int feedbackId,
        int applicationId,
        int committeeMemberId,
        String studentId,
        String studentName,
        String scholarshipName,
        String category,
        String decision,
        String interviewScore,
        String feedbackDate,
        String writer,
        boolean feedbackExists,
        String goodPoints,
        String remarks
    ) {
        this.feedbackId = feedbackId;
        this.applicationId = applicationId;
        this.committeeMemberId = committeeMemberId;
        this.studentId = studentId == null ? "" : studentId.trim();
        this.studentName = studentName == null ? "" : studentName.trim();
        this.scholarshipName = scholarshipName == null ? "" : scholarshipName.trim();
        this.category = category == null ? "" : category.trim();
        this.decision = decision == null ? "Pending Result" : decision.trim();
        this.interviewScore = interviewScore == null ? "Pending Interview" : interviewScore.trim();
        this.feedbackDate = feedbackDate == null ? "" : feedbackDate.trim();
        this.writer = writer == null ? "" : writer.trim();
        this.feedbackExists = feedbackExists;
        this.goodPoints = goodPoints == null ? "" : goodPoints.trim();
        this.remarks = remarks == null ? "" : remarks.trim();
    }

    // Domain functionality: ownership check for NFR-04
    public boolean belongsToStudent(String targetStudentId) {
        return targetStudentId != null && studentId.equalsIgnoreCase(targetStudentId.trim());
    }

    // Domain functionality: publishes committee review feedback onto this Feedback entity
    public void publishReview(
        String decisionLabel,
        String writerName,
        String date,
        String score,
        String strengths,
        String remarksText,
        boolean visibleToStudent
    ) {
        this.decision = decisionLabel == null ? this.decision : decisionLabel.trim();
        this.writer = writerName == null ? "" : writerName.trim();
        if (visibleToStudent && remarksText != null && !remarksText.trim().isEmpty()) {
            this.feedbackExists = true;
            this.feedbackDate = date == null ? "" : date.trim();
            this.interviewScore = score == null ? "Not Conducted" : score.trim();
            this.goodPoints = strengths == null ? "" : strengths.trim();
            this.remarks = remarksText.trim();
        }
    }

    public int getFeedbackId() { return feedbackId; }
    public int getApplicationId() { return applicationId; }
    public int getCommitteeMemberId() { return committeeMemberId; }
    public String getStudentId() { return studentId; }
    public String getStudentName() { return studentName; }
    public String getScholarshipName() { return scholarshipName; }
    public String getCategory() { return category; }
    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }
    public String getInterviewScore() { return interviewScore; }
    public void setInterviewScore(String interviewScore) { this.interviewScore = interviewScore; }
    public String getFeedbackDate() { return feedbackDate; }
    public void setFeedbackDate(String feedbackDate) { this.feedbackDate = feedbackDate; }
    public String getWriter() { return writer; }
    public void setWriter(String writer) { this.writer = writer; }
    public boolean hasFeedback() { return feedbackExists; }
    public void setFeedbackExists(boolean feedbackExists) { this.feedbackExists = feedbackExists; }
    public String getGoodPoints() { return goodPoints; }
    public void setGoodPoints(String goodPoints) { this.goodPoints = goodPoints; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}

