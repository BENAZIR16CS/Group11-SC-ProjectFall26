package controller.student;

import view.auth.Login;
import view.shared.DashboardFrame;
import view.student.CheckEligibility;

/** Handles the buttons on the student dashboard. */
public class StudentDashboardController {
    public void goBack(DashboardFrame dashboard) {
        new Login();
        dashboard.dispose();
    }

    public void openOption(String option, DashboardFrame dashboard) {
        if ("Check Eligibility Criteria".equals(option)) {
            new CheckEligibility();
            dashboard.dispose();
            return;
        }

        dashboard.showMessage(option + " will be connected when its screen is ready.");
    }
}
