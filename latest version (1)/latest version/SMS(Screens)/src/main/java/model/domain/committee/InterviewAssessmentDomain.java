package model.domain.committee;

/** Holds interview attendance, three 0–10 scores, notes, and the calculated average. */
public class InterviewAssessmentDomain {
    private static final int SCORE_LIMIT = 10;
    private final boolean attended;
    private final int[] scores;
    private final String notes;

    public InterviewAssessmentDomain(boolean attended, int[] scores, String notes) {
        if (scores == null || scores.length != 3) {
            throw new IllegalArgumentException("Enter a score for each interview criterion.");
        }
        this.attended = attended;
        this.scores = scores.clone();
        this.notes = notes == null ? "" : notes.trim();
        for (int score : this.scores) {
            if (score < 0 || score > SCORE_LIMIT) {
                throw new IllegalArgumentException("Each interview score must be from 0 to 10.");
            }
        }
        if (!attended && (this.scores[0] != 0 || this.scores[1] != 0 || this.scores[2] != 0)) {
            throw new IllegalArgumentException("Absent students must have zero scores.");
        }
        if (!this.notes.isEmpty() && this.notes.matches("\\d+")) {
            throw new IllegalArgumentException("Assessment notes cannot contain only digits. Add text as well.");
        }
    }

    public boolean wasAttended() { return attended; }
    public int[] getScores() { return scores.clone(); }
    public String getNotes() { return notes; }

    public double getAverageScore() {
        return attended ? (scores[0] + scores[1] + scores[2]) / 3.0 : 0.0;
    }
}
