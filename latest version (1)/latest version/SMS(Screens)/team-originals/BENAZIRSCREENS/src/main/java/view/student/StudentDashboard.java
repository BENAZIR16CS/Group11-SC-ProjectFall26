package view.student;

import view.shared.DashboardFrame;

/** Shows the options available to a student. */
public class StudentDashboard extends DashboardFrame {
    private static final String[][] OPTIONS = {
        { "View Available Scholarships", "Browse scholarships that are open." },
        { "Check Eligibility Criteria", "Enter your details to see the eligibility screen." },
        { "Submit Application", "The application form will be added later." },
        { "Track Application", "Application tracking will be added later." },
        { "View Feedback", "Committee feedback will be added later." }
    };

    public StudentDashboard() {
        super("Student Dashboard", OPTIONS, true);
    }
}
