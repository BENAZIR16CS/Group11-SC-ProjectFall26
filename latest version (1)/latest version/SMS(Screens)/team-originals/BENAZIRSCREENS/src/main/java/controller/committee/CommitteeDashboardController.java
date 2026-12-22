package controller.committee;

import view.auth.Login;
import view.shared.DashboardFrame;

/** Handles the buttons on the committee dashboard. */
public class CommitteeDashboardController {
    public void goBack(DashboardFrame dashboard) {
        new Login();
        dashboard.dispose();
    }

    public void openOption(String option, DashboardFrame dashboard) {
        dashboard.showMessage(option + " will be connected when its screen is ready.");
    }
}
