package view.committee;

import view.shared.DashboardFrame;

/** Shows the options available to a committee member. */
public class CommitteeDashboard extends DashboardFrame {
    private static final String[][] OPTIONS = {
        { "Advertise Scholarship", "Create a scholarship announcement." },
        { "Verify Student Applications", "Review student application documents." },
        { "Schedule Interview", "Set interview dates and times." },
        { "Conduct Interview", "Record the interview result." },
        { "Generate Scholarship Result", "Prepare the final scholarship results." },
        { "Generate Feedback", "Write feedback for students." }
    };

    public CommitteeDashboard() {
        super("Committee Dashboard", OPTIONS, false);
    }
}
