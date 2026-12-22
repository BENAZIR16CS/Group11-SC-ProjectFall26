package view.student;

import view.shared.DashboardFrame;

/** Shows the options available to a student. */
public class StudentDashboard extends DashboardFrame {
    private static final String[][] OPTIONS = {
        { "View Available Scholarships", "Browse committee advertisements and apply to an open scholarship." },
        { "Check Eligibility Criteria", "Enter your details to see the eligibility screen." },
        { "Submit Application", "Complete and submit a scholarship application." },
        { "Track Application", "Check the status of your application." },
        { "Request Feedback", "Ask the committee about your final result." }
    };

    public StudentDashboard() {
        super("Student Dashboard", OPTIONS, true);
    }
}

